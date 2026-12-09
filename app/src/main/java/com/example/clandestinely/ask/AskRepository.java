package com.example.clandestinely.ask;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.clandestinely.data.model.CurrentWeather;
import com.example.clandestinely.data.model.HazardExpiry;
import com.example.clandestinely.data.model.HazardReport;
import com.example.clandestinely.data.model.Schema;
import com.example.clandestinely.data.model.TipCacheKey;
import com.example.clandestinely.data.repository.CurrentWeatherStates;
import com.example.clandestinely.data.repository.FirestoreDb;
import com.example.clandestinely.route.data.GraphRepository;
import com.example.clandestinely.route.model.Node;
import com.example.clandestinely.tips.ai.AiTipRepository;
import com.example.clandestinely.ui.settings.HealthPrefs;
import com.example.clandestinely.ui.settings.SavedLocation;
import com.example.clandestinely.ui.settings.SavedLocationStore;
import com.example.clandestinely.ui.theme.LanguageHelper;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;
import com.google.firebase.Timestamp;
import com.google.firebase.ai.FirebaseAI;
import com.google.firebase.ai.GenerativeModel;
import com.google.firebase.ai.java.GenerativeModelFutures;
import com.google.firebase.ai.type.Content;
import com.google.firebase.ai.type.GenerateContentResponse;
import com.google.firebase.ai.type.GenerationConfig;
import com.google.firebase.ai.type.GenerativeBackend;
import com.google.firebase.ai.type.HarmBlockThreshold;
import com.google.firebase.ai.type.HarmCategory;
import com.google.firebase.ai.type.SafetySetting;
import com.google.firebase.ai.type.ThinkingConfig;
import com.google.firebase.ai.type.ThinkingLevel;
import com.google.firebase.firestore.DocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Ask CuacaUM (M3b, FR3.4–3.6). For each question:
 *
 * 1. Build the context pack from the freshest data (see {@link AskContext}):
 *    weather from M1, active hazards and today's campus notes from Firestore, profile from the phone.
 * 2. Ask Gemini (Firebase AI Logic). The whole answer has a 5 second budget (NFR1).
 * 3. Check the answer with {@link AskGuardrail}.
 * 4. Anything fails (offline, timeout, daily limit, failed check) → the rule-based forecast summary
 *    from {@link AskFallback} (FR3.6).
 *
 * Questions and answers are never saved anywhere.
 */
public final class AskRepository {

    private static final String TAG = "AskRepository";

    /** NFR1: an AI answer within 5 s of tapping Send, otherwise the rule-based summary. */
    private static final long ANSWER_DEADLINE_MS = 5000;
    /** Gemini always gets at least this long, even if loading hazards and notes was slow. */
    private static final long MIN_GEMINI_MS = 4000;
    /**
     * After the summary is shown at the deadline, a late AI answer still replaces it if it comes
     * within this long of sending. After that we give up on it.
     */
    private static final long LATE_ANSWER_MS = 15000;
    /** How long we wait for hazards and campus notes before going on without them. */
    private static final long CONTEXT_WAIT_MS = 1000;
    /** Gemini questions per phone per day, to protect the free quota. Team decision. */
    public static final int DAILY_LIMIT = 30;
    /** Campus notes older than this are ignored, so the AI never repeats stale news. */
    private static final long NOTES_MAX_AGE_MS = 36 * 60 * 60 * 1000L;
    /** Campus notes are read again after this long. */
    private static final long NOTES_REFRESH_MS = 60 * 60 * 1000L;
    /** A hazard further than this from every named place is described as "campus". */
    private static final double NEAR_PLACE_METRES = 400;

    public static final String NOTES_COLLECTION = "ai_context";
    public static final String NOTES_DOC = "campus_notes";

    /** What the screen shows for one question. */
    public static final class Answer {
        public enum Kind { AI, OFF_TOPIC, SUMMARY, NO_WEATHER }
        public enum Why { NONE, OFFLINE_OR_ERROR, DAILY_LIMIT, FAILED_CHECK, STILL_WAITING }

        public final Kind kind;
        public final Why why;
        /** The AI answer (kind AI). */
        @Nullable public final String text;
        @Nullable public final String verdict;
        /** The hours the answer is based on, in forecast order. */
        public final List<String> hoursUsed;
        /** The rule-based summary (kind SUMMARY). */
        @Nullable public final AskFallback.Summary summary;

        Answer(Kind kind, Why why, @Nullable String text, @Nullable String verdict,
               List<String> hoursUsed, @Nullable AskFallback.Summary summary) {
            this.kind = kind;
            this.why = why;
            this.text = text;
            this.verdict = verdict;
            this.hoursUsed = hoursUsed;
            this.summary = summary;
        }
    }

    public interface Callback {
        /**
         * Called on any thread. Usually once. If Gemini is slow, it's called first with the
         * summary and {@code stillWaiting = true}, then again with the final answer
         * ({@code stillWaiting = false}), which replaces the summary.
         */
        void onAnswer(@NonNull Answer answer, boolean stillWaiting);
    }

    private static volatile AskRepository instance;

    public static AskRepository get(@NonNull Context context) {
        if (instance == null) {
            synchronized (AskRepository.class) {
                if (instance == null) instance = new AskRepository(context.getApplicationContext());
            }
        }
        return instance;
    }

    private final Context app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService background = Executors.newSingleThreadExecutor();
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor();
    private volatile List<Node> places = Collections.emptyList();
    private volatile String notesText;
    private volatile String notesDate;
    private volatile long notesReadAt;
    private GenerativeModelFutures model;

    private AskRepository(Context app) {
        this.app = app;
        background.execute(() -> {                    // campus places, for "flood near Main Library"
            try {
                places = new GraphRepository(app).load().getPlaces();
            } catch (Exception e) {
                Log.w(TAG, "Could not load campus places: " + e.getClass().getSimpleName());
            }
        });
    }

    /**
     * Gets Gemini ready before the first question (creates the model and fetches the App Check
     * token), so the first answer doesn't spend its 5 seconds on setup. Call when the chat opens.
     */
    public void warmUp() {
        background.execute(() -> {
            try {
                model();
                com.google.firebase.appcheck.FirebaseAppCheck.getInstance().getAppCheckToken(false);
            } catch (RuntimeException e) {
                Log.w(TAG, "Warm-up failed: " + e.getClass().getSimpleName());
            }
        });
    }

    /**
     * Answers one question.
     * @param question already cleaned with {@link AskPrompt#cleanQuestion}
     * @param earlier  the questions and answers shown so far in this chat
     */
    public void ask(@NonNull String question, @NonNull List<AskContext.Turn> earlier, @NonNull Callback callback) {
        CurrentWeather now = CurrentWeatherStates.latestWeather();
        long nowMs = System.currentTimeMillis();
        long deadline = nowMs + ANSWER_DEADLINE_MS;
        List<AskContext.Hour> hours = AskContext.hoursFrom(CurrentWeatherStates.hourly(), today(nowMs));
        if (hours.isEmpty()) {
            callback.onAnswer(new Answer(Answer.Kind.NO_WEATHER, Answer.Why.NONE, null, null,
                    Collections.<String>emptyList(), null), false);
            return;
        }
        int ageMinutes = now != null && now.updatedAt > 0 ? (int) ((nowMs - now.updatedAt) / 60000) : -1;

        // Wait for hazards + campus notes, but never longer than CONTEXT_WAIT_MS.
        final List<AskContext.Hazard> hazards = Collections.synchronizedList(new ArrayList<>());
        final AtomicBoolean started = new AtomicBoolean(false);
        final int[] pending = {2};
        Runnable go = () -> {
            if (!started.compareAndSet(false, true)) return;
            AskContext context = new AskContext(question, LanguageHelper.get(), clock(nowMs), ageMinutes,
                    now, hours, sensitivities(), savedPlaces(), new ArrayList<>(hazards),
                    notesText, notesDate, earlier);
            answer(context, callback, deadline);
        };
        Runnable oneDone = () -> {
            synchronized (pending) {
                if (--pending[0] == 0) go.run();
            }
        };
        main.postDelayed(go, CONTEXT_WAIT_MS);

        loadHazards(nowMs, hazards, oneDone);
        loadNotes(nowMs, oneDone);
    }

    // ---------- 1. the context pack ----------

    private void loadHazards(long nowMs, List<AskContext.Hazard> into, Runnable done) {
        try {
            FirestoreDb.get().collection(Schema.HAZARD_REPORTS)
                    .whereGreaterThan("expiresAt", Timestamp.now())
                    .limit(10)
                    .get()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful() && task.getResult() != null) {
                            for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                                HazardReport r = doc.toObject(HazardReport.class);
                                if (r == null || !r.isActiveAt(nowMs) || r.getExpiresAt() == null) continue;
                                int left = (int) ((r.getExpiresAt().toDate().getTime() - nowMs) / 60000);
                                into.add(new AskContext.Hazard(r.getCategory(), nearestPlace(r), left));
                            }
                        }
                        done.run();
                    });
        } catch (RuntimeException e) {
            done.run();
        }
    }

    /** Today's campus notes (ai_context/campus_notes), read at most once an hour. */
    private void loadNotes(long nowMs, Runnable done) {
        if (nowMs - notesReadAt < NOTES_REFRESH_MS) {
            done.run();
            return;
        }
        try {
            FirestoreDb.get().collection(NOTES_COLLECTION).document(NOTES_DOC).get()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            notesReadAt = nowMs;
                            DocumentSnapshot doc = task.getResult();
                            String text = doc != null ? doc.getString("text") : null;
                            Timestamp updated = doc != null ? doc.getTimestamp("updatedAt") : null;
                            boolean fresh = updated != null
                                    && nowMs - updated.toDate().getTime() < NOTES_MAX_AGE_MS;
                            if (text != null && !text.trim().isEmpty() && fresh) {
                                notesText = text.trim().length() > 1500 ? text.trim().substring(0, 1500) : text.trim();
                                notesDate = today(updated.toDate().getTime());
                            } else {
                                notesText = null;      // missing or out of date: leave it out
                                notesDate = null;
                            }
                        }
                        done.run();
                    });
        } catch (RuntimeException e) {
            done.run();
        }
    }

    private String nearestPlace(HazardReport r) {
        if (r.getLocation() == null) return "campus";
        double lat = r.getLocation().getLatitude();
        double lon = r.getLocation().getLongitude();
        String best = "campus";
        double bestMetres = NEAR_PLACE_METRES;
        for (Node n : places) {
            double dLat = Math.toRadians(n.getLat() - lat);
            double dLon = Math.toRadians(n.getLon() - lon) * Math.cos(Math.toRadians(lat));
            double metres = 6371000 * Math.sqrt(dLat * dLat + dLon * dLon);
            if (metres < bestMetres) {
                bestMetres = metres;
                best = n.getName();
            }
        }
        return best;
    }

    private List<String> sensitivities() {
        return TipCacheKey.sensitivitiesOf(HealthPrefs.load(app));
    }

    private List<String> savedPlaces() {
        Set<String> names = new LinkedHashSet<>();
        for (SavedLocation s : SavedLocationStore.load(app)) {
            if (s.name != null && !s.name.trim().isEmpty()) names.add(s.name.trim());
            if (names.size() == 5) break;
        }
        return new ArrayList<>(names);
    }

    // ---------- 2–4. Gemini, guardrail, fallback ----------

    private void answer(AskContext context, Callback callback, long deadline) {
        if (!takeFromDailyLimit()) {
            callback.onAnswer(summary(context, Answer.Why.DAILY_LIMIT), false);
            return;
        }
        final ListenableFuture<GenerateContentResponse> call;
        final long sentAt = System.currentTimeMillis();
        final AtomicBoolean finished = new AtomicBoolean(false);
        final Object lock = new Object();   // the summary can't be shown after the final answer
        try {
            Content prompt = new Content.Builder().addText(AskPrompt.userPrompt(context)).build();
            call = Futures.withTimeout(model().generateContent(prompt), LATE_ANSWER_MS, TimeUnit.MILLISECONDS, timer);
            // NFR1: if Gemini hasn't answered by the deadline, show the summary now; a late AI
            // answer replaces it later.
            long timeLeft = Math.max(MIN_GEMINI_MS, deadline - System.currentTimeMillis());
            timer.schedule(() -> {
                synchronized (lock) {
                    if (!finished.get()) callback.onAnswer(summary(context, Answer.Why.STILL_WAITING), true);
                }
            }, timeLeft, TimeUnit.MILLISECONDS);
        } catch (RuntimeException e) {
            Log.w(TAG, "Gemini not available: " + e.getClass().getSimpleName());
            callback.onAnswer(summary(context, Answer.Why.OFFLINE_OR_ERROR), false);
            return;
        }
        Futures.addCallback(call, new FutureCallback<GenerateContentResponse>() {
            @Override
            public void onSuccess(GenerateContentResponse response) {
                synchronized (lock) {
                    finished.set(true);
                }
                Log.d(TAG, "Gemini answered in " + (System.currentTimeMillis() - sentAt) + " ms");
                AskGuardrail.Result check;
                AskPrompt.Reply reply;
                try {
                    reply = AskPrompt.parse(response.getText());
                    check = AskGuardrail.check(reply, context);
                } catch (RuntimeException e) {
                    Log.w(TAG, "Could not read Gemini reply: " + e.getClass().getSimpleName());
                    callback.onAnswer(summary(context, Answer.Why.OFFLINE_OR_ERROR), false);
                    return;
                }
                if (!check.ok) {
                    Log.w(TAG, "Answer rejected (" + AskPrompt.PROMPT_VERSION + "): " + check.reason);
                    callback.onAnswer(summary(context, Answer.Why.FAILED_CHECK), false);
                } else if (check.offTopic) {
                    callback.onAnswer(new Answer(Answer.Kind.OFF_TOPIC, Answer.Why.NONE, null, null,
                            Collections.<String>emptyList(), null), false);
                } else {
                    callback.onAnswer(new Answer(Answer.Kind.AI, Answer.Why.NONE, check.text, reply.verdict,
                            inForecastOrder(reply.hoursUsed, context), null), false);
                }
            }

            @Override
            public void onFailure(@NonNull Throwable t) {
                synchronized (lock) {
                    finished.set(true);
                }
                // Offline, timeout, quota, safety filter, App Check, ...
                Log.w(TAG, "Gemini failed after " + (System.currentTimeMillis() - sentAt) + " ms: "
                        + t.getClass().getSimpleName() + ": " + t.getMessage());
                callback.onAnswer(summary(context, Answer.Why.OFFLINE_OR_ERROR), false);
            }
        }, MoreExecutors.directExecutor());
    }

    private static Answer summary(AskContext context, Answer.Why why) {
        AskFallback.Summary s = AskFallback.summarise(context.question, context.hours);
        return new Answer(Answer.Kind.SUMMARY, why, null, null,
                s == null ? Collections.<String>emptyList() : s.hoursUsed, s);
    }

    private static List<String> inForecastOrder(List<String> slots, AskContext context) {
        List<String> ordered = new ArrayList<>();
        for (String slot : context.slots()) {
            if (slots.contains(slot)) ordered.add(slot);
        }
        return ordered;
    }

    /** True if this phone may ask Gemini again today (and counts this question). */
    private synchronized boolean takeFromDailyLimit() {
        SharedPreferences prefs = app.getSharedPreferences("ask", Context.MODE_PRIVATE);
        String day = today(System.currentTimeMillis());
        int used = day.equals(prefs.getString("day", "")) ? prefs.getInt("count", 0) : 0;
        if (used >= DAILY_LIMIT) return false;
        prefs.edit().putString("day", day).putInt("count", used + 1).apply();
        return true;
    }

    private synchronized GenerativeModelFutures model() {
        if (model == null) {
            Map<String, com.google.firebase.ai.type.Schema> fields = new HashMap<>();
            // Schema.boolean() can't be called from Java ("boolean" is a Java keyword), so this is a
            // "true" / "false" text field. AskPrompt.parse reads both forms.
            fields.put("on_topic", com.google.firebase.ai.type.Schema.enumeration(
                    Arrays.asList("true", "false"),
                    "\"false\" if the question is not about weather or campus safety."));
            fields.put("answer", com.google.firebase.ai.type.Schema.str(
                    "The answer, at most 4 short sentences. Empty if off topic."));
            fields.put("hours_used", com.google.firebase.ai.type.Schema.array(
                    com.google.firebase.ai.type.Schema.str("A slot copied from next_24_hours.")));
            fields.put("verdict", com.google.firebase.ai.type.Schema.enumeration(
                    AskPrompt.VERDICTS, "go, caution, avoid or info."));
            GenerationConfig config = new GenerationConfig.Builder()
                    .setResponseMimeType("application/json")
                    .setResponseSchema(com.google.firebase.ai.type.Schema.obj(fields))
                    .setMaxOutputTokens(1024)
                    .setThinkingConfig(new ThinkingConfig.Builder()
                            .setThinkingLevel(ThinkingLevel.MINIMAL)
                            .build())
                    .build();

            List<SafetySetting> safety = Arrays.asList(
                    new SafetySetting(HarmCategory.HARASSMENT, HarmBlockThreshold.LOW_AND_ABOVE, null),
                    new SafetySetting(HarmCategory.HATE_SPEECH, HarmBlockThreshold.LOW_AND_ABOVE, null),
                    new SafetySetting(HarmCategory.SEXUALLY_EXPLICIT, HarmBlockThreshold.LOW_AND_ABOVE, null),
                    new SafetySetting(HarmCategory.DANGEROUS_CONTENT, HarmBlockThreshold.MEDIUM_AND_ABOVE, null));

            Content system = new Content.Builder().addText(AskPrompt.SYSTEM_INSTRUCTION).build();
            GenerativeModel gemini = FirebaseAI.getInstance(GenerativeBackend.googleAI())
                    .generativeModel(AiTipRepository.MODEL_NAME, config, safety,
                            /* tools */ null, /* toolConfig */ null, system);
            model = GenerativeModelFutures.from(gemini);
        }
        return model;
    }

    private static String today(long millis) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        f.setTimeZone(HazardExpiry.MALAYSIA);
        return f.format(new Date(millis));
    }

    private static String clock(long millis) {
        SimpleDateFormat f = new SimpleDateFormat("HH:mm", Locale.US);
        f.setTimeZone(HazardExpiry.MALAYSIA);
        return f.format(new Date(millis));
    }
}