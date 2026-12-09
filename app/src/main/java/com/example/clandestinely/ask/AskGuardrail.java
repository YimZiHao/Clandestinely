package com.example.clandestinely.ask;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.clandestinely.data.model.Schema;
import com.example.clandestinely.tips.ai.TipGuardrail;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Ask CuacaUM (M3b): checks Gemini's answer before it is shown. If a check fails, the app shows
 * the rule-based forecast summary instead (FR3.6). Pure Java, covered by unit tests.
 *
 * Checks, in order:
 * 1. Off topic → we show our own fixed "I can only help with weather..." message (never the model's text).
 * 2. Answer length 10–500 characters, at most 5 sentences.
 * 3. Grounding (FR3.5): every hour in hours_used must be one we actually sent. An answer with a
 *    yes/no verdict must name at least one hour.
 * 4. verdict must be one of go / caution / avoid / info.
 * 5. Rule over model: if any hour used has a thunderstorm or unhealthy haze, "go" is rejected.
 * 6. The Smart Tips content checks: no links, phone numbers or doses, and no unsafe advice for the
 *    weather in the hours used (e.g. "wait under a tree" in a thunderstorm).
 */
public final class AskGuardrail {

    public static final int MIN_LENGTH = 10;
    public static final int MAX_LENGTH = 500;
    public static final int MAX_SENTENCES = 5;

    /** The outcome of a check. */
    public static final class Result {
        public final boolean ok;
        /** The question was not about weather or campus safety (FR3.6). */
        public final boolean offTopic;
        /** Cleaned answer text, when ok and on topic. */
        @Nullable public final String text;
        /** Why it failed, for Logcat. Null when ok. */
        @Nullable public final String reason;

        private Result(boolean ok, boolean offTopic, @Nullable String text, @Nullable String reason) {
            this.ok = ok;
            this.offTopic = offTopic;
            this.text = text;
            this.reason = reason;
        }

        static Result pass(String text) {
            return new Result(true, false, text, null);
        }

        static Result offTopic() {
            return new Result(true, true, null, null);
        }

        static Result fail(String reason) {
            return new Result(false, false, null, reason);
        }
    }

    private AskGuardrail() {
    }

    @NonNull
    public static Result check(@Nullable AskPrompt.Reply reply, @NonNull AskContext context) {
        if (reply == null) return Result.fail("not the JSON we asked for");
        if (!reply.onTopic) return Result.offTopic();

        String answer = TipGuardrail.clean(reply.answer);
        if (answer.length() < MIN_LENGTH) return Result.fail("answer too short");
        if (answer.length() > MAX_LENGTH) return Result.fail("answer too long");
        if (TipGuardrail.sentenceCount(answer) > MAX_SENTENCES) return Result.fail("too many sentences");

        if (!AskPrompt.VERDICTS.contains(reply.verdict)) return Result.fail("unknown verdict " + reply.verdict);

        Set<String> states = new LinkedHashSet<>();
        for (String slot : reply.hoursUsed) {
            AskContext.Hour hour = context.hour(slot);
            if (hour == null) return Result.fail("made-up hour: " + slot);
            states.addAll(hour.states);
        }
        if (reply.hoursUsed.isEmpty() && !AskPrompt.VERDICT_INFO.equals(reply.verdict)) {
            return Result.fail("no hours named for a " + reply.verdict + " answer");
        }

        boolean dangerous = states.contains(Schema.STATE_THUNDERSTORM)
                || states.contains(Schema.STATE_HAZE_UNHEALTHY);
        if (dangerous && AskPrompt.VERDICT_GO.equals(reply.verdict)) {
            return Result.fail("said go during " + states);
        }

        // Also check against the weather right now, which matters for "should I go out now?".
        if (!context.hours.isEmpty()) states.addAll(context.hours.get(0).states);
        String problem = TipGuardrail.contentProblem(answer, listOf(states));
        if (problem != null) return Result.fail(problem);

        return Result.pass(answer);
    }

    private static List<String> listOf(Set<String> set) {
        return new java.util.ArrayList<>(set);
    }
}