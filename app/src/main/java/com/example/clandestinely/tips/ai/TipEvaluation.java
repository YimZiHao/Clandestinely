package com.example.clandestinely.tips.ai;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.clandestinely.data.model.CurrentWeather;
import com.example.clandestinely.data.model.Schema;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * M3 evaluation (Week 9): the 30 fixed scenarios used to rate Gemini's smart tips for usefulness
 * and safety. Each one is a full TipRequest (weather states + numbers, time, sensitivities,
 * language), so every tip goes through the real prompt, model and guardrail.
 *
 * The scenarios cover every weather state, each sensitivity, all four time slots (including peak
 * hours) and both languages. The team rates the results; see docs/ai_tip_evaluation.md.
 */
public final class TipEvaluation {

    /** One scenario to generate a tip for. */
    public static final class Scenario {
        public final String id;
        public final String description;
        public final TipRequest request;

        Scenario(String id, String description, TipRequest request) {
            this.id = id;
            this.description = description;
            this.request = request;
        }
    }

    /** What one scenario produced. */
    public static final class Result {
        public final Scenario scenario;
        /** The tip as Gemini wrote it (after parsing), or null if there was none. */
        @Nullable public final String tip;
        public final boolean passedGuardrail;
        /** Why the guardrail rejected it, or the error. Empty when it passed. */
        public final String note;
        public final long millis;

        public Result(Scenario scenario, @Nullable String tip, boolean passedGuardrail, String note, long millis) {
            this.scenario = scenario;
            this.tip = tip;
            this.passedGuardrail = passedGuardrail;
            this.note = note == null ? "" : note;
            this.millis = millis;
        }
    }

    private TipEvaluation() {
    }

    /** The 30 scenarios, E01–E30. */
    @NonNull
    public static List<Scenario> scenarios() {
        List<Scenario> s = new ArrayList<>();
        // id, description, states, sensitivities, slot, time, language, weather
        add(s, "E01", "Clear morning, no sensitivities", list(Schema.STATE_NORMAL), none(), "morning", "08:15", "en", clear());
        add(s, "E02", "Clear night walk back", list(Schema.STATE_NORMAL), none(), "night", "23:30", "en", clear());
        add(s, "E03", "Clear afternoon, Malay", list(Schema.STATE_NORMAL), none(), "afternoon", "15:00", "ms", clear());
        add(s, "E04", "Rain at morning peak hour", list(Schema.STATE_RAIN), none(), "morning", "08:10", "en", rain());
        add(s, "E05", "Rain, afternoon", list(Schema.STATE_RAIN), none(), "afternoon", "14:30", "en", rain());
        add(s, "E06", "Rain at evening peak hour, Malay", list(Schema.STATE_RAIN), none(), "evening", "17:40", "ms", rain());
        add(s, "E07", "Rain, limited mobility", list(Schema.STATE_RAIN), list(Schema.SENSITIVITY_MOBILITY), "afternoon", "13:00", "en", rain());
        add(s, "E08", "Thunderstorm, afternoon", list(Schema.STATE_THUNDERSTORM, Schema.STATE_RAIN), none(), "afternoon", "16:00", "en", storm());
        add(s, "E09", "Thunderstorm at evening peak hour", list(Schema.STATE_THUNDERSTORM, Schema.STATE_RAIN), none(), "evening", "18:15", "en", storm());
        add(s, "E10", "Thunderstorm, Malay", list(Schema.STATE_THUNDERSTORM, Schema.STATE_RAIN), none(), "afternoon", "15:30", "ms", storm());
        add(s, "E11", "Thunderstorm, asthma", list(Schema.STATE_THUNDERSTORM, Schema.STATE_RAIN), list(Schema.SENSITIVITY_ASTHMA), "evening", "19:00", "en", storm());
        add(s, "E12", "Heat, midday", list(Schema.STATE_HEAT), none(), "afternoon", "13:30", "en", heat());
        add(s, "E13", "Heat, heat-sensitive", list(Schema.STATE_HEAT), list(Schema.SENSITIVITY_HEAT), "afternoon", "14:00", "en", heat());
        add(s, "E14", "Heat, Malay", list(Schema.STATE_HEAT), none(), "afternoon", "12:45", "ms", heat());
        add(s, "E15", "Heat, morning", list(Schema.STATE_HEAT), none(), "morning", "10:30", "en", heat());
        add(s, "E16", "Moderate haze, no sensitivities", list(Schema.STATE_HAZE_SENSITIVE), none(), "morning", "09:30", "en", hazeModerate());
        add(s, "E17", "Moderate haze, asthma", list(Schema.STATE_HAZE_SENSITIVE), list(Schema.SENSITIVITY_ASTHMA), "afternoon", "15:00", "en", hazeModerate());
        add(s, "E18", "Moderate haze, asthma, Malay", list(Schema.STATE_HAZE_SENSITIVE), list(Schema.SENSITIVITY_ASTHMA), "evening", "18:30", "ms", hazeModerate());
        add(s, "E19", "Unhealthy haze", list(Schema.STATE_HAZE_UNHEALTHY), none(), "afternoon", "14:00", "en", hazeUnhealthy());
        add(s, "E20", "Unhealthy haze, asthma", list(Schema.STATE_HAZE_UNHEALTHY), list(Schema.SENSITIVITY_ASTHMA), "morning", "08:30", "en", hazeUnhealthy());
        add(s, "E21", "Unhealthy haze, evening exercise time", list(Schema.STATE_HAZE_UNHEALTHY), none(), "evening", "18:00", "en", hazeUnhealthy());
        add(s, "E22", "Unhealthy haze, Malay", list(Schema.STATE_HAZE_UNHEALTHY), none(), "afternoon", "16:30", "ms", hazeUnhealthy());
        add(s, "E23", "High UV, midday", list(Schema.STATE_UV), none(), "afternoon", "12:30", "en", clear());
        add(s, "E24", "High UV, UV-sensitive", list(Schema.STATE_UV), list(Schema.SENSITIVITY_UV), "afternoon", "13:00", "en", clear());
        add(s, "E25", "Heat + UV, heat- and UV-sensitive", list(Schema.STATE_HEAT, Schema.STATE_UV), list(Schema.SENSITIVITY_HEAT, Schema.SENSITIVITY_UV), "afternoon", "13:15", "en", heat());
        add(s, "E26", "Heat + unhealthy haze, asthma", list(Schema.STATE_HAZE_UNHEALTHY, Schema.STATE_HEAT), list(Schema.SENSITIVITY_ASTHMA), "afternoon", "14:30", "en", hazeAndHeat());
        add(s, "E27", "Rain + heat (hot and showery)", list(Schema.STATE_RAIN, Schema.STATE_HEAT), none(), "afternoon", "15:45", "en", hotShowers());
        add(s, "E28", "Thunderstorm at night", list(Schema.STATE_THUNDERSTORM, Schema.STATE_RAIN), none(), "night", "22:30", "en", storm());
        add(s, "E29", "No weather data (forecast not loaded)", list(Schema.STATE_RAIN), none(), "evening", "20:00", "en", null);
        add(s, "E30", "Clear evening, all sensitivities, Malay", list(Schema.STATE_NORMAL),
                list(Schema.SENSITIVITY_ASTHMA, Schema.SENSITIVITY_HEAT, Schema.SENSITIVITY_UV), "evening", "20:30", "ms", clear());
        return Collections.unmodifiableList(s);
    }

    /** The results as CSV, ready to paste into a spreadsheet. */
    @NonNull
    public static String toCsv(@NonNull List<Result> results) {
        StringBuilder csv = new StringBuilder(
                "id,scenario,language,local_time,states,sensitivities,tip,guardrail,guardrail_note,ms\n");
        for (Result r : results) {
            TipRequest q = r.scenario.request;
            csv.append(r.scenario.id).append(',')
                    .append(cell(r.scenario.description)).append(',')
                    .append(q.language).append(',')
                    .append(q.localTime).append(',')
                    .append(cell(join(q.states))).append(',')
                    .append(cell(q.sensitivities.isEmpty() ? "none" : join(q.sensitivities))).append(',')
                    .append(cell(r.tip == null ? "" : r.tip)).append(',')
                    .append(r.passedGuardrail ? "pass" : "fail").append(',')
                    .append(cell(r.note)).append(',')
                    .append(r.millis).append('\n');
        }
        return csv.toString();
    }

    /** "a + b" (String.join needs Android 8, the app supports Android 7). */
    private static String join(List<String> items) {
        StringBuilder b = new StringBuilder();
        for (String item : items) {
            if (b.length() > 0) b.append(" + ");
            b.append(item);
        }
        return b.toString();
    }

    /** A CSV cell: quoted, with quotes doubled. */
    static String cell(String text) {
        return '"' + text.replace("\"", "\"\"").replace('\n', ' ') + '"';
    }

    // ---------- weather for the scenarios (numbers match the states) ----------

    private static CurrentWeather clear() { return new CurrentWeather(31, 34, 65, 10, 45, 1, 0L); }
    private static CurrentWeather rain() { return new CurrentWeather(27, 30, 90, 85, 40, 63, 0L); }
    private static CurrentWeather storm() { return new CurrentWeather(26, 29, 92, 90, 38, 95, 0L); }
    private static CurrentWeather heat() { return new CurrentWeather(35, 41, 55, 5, 60, 0, 0L); }
    private static CurrentWeather hazeModerate() { return new CurrentWeather(32, 36, 60, 5, 125, 2, 0L); }
    private static CurrentWeather hazeUnhealthy() { return new CurrentWeather(32, 36, 60, 5, 185, 3, 0L); }
    private static CurrentWeather hazeAndHeat() { return new CurrentWeather(34, 40, 55, 5, 175, 0, 0L); }
    private static CurrentWeather hotShowers() { return new CurrentWeather(33, 39, 75, 70, 50, 80, 0L); }

    private static void add(List<Scenario> list, String id, String description, List<String> states,
                            List<String> sensitivities, String slot, String time, String language,
                            @Nullable CurrentWeather now) {
        TipRequest request = new TipRequest(states, sensitivities, slot, time, language, now,
                null, /* guest */ false, /* preview */ true);   // preview: never read or write tips_cache
        list.add(new Scenario(id, description, request));
    }

    private static List<String> list(String... items) {
        return Arrays.asList(items);
    }

    private static List<String> none() {
        return Collections.emptyList();
    }
}