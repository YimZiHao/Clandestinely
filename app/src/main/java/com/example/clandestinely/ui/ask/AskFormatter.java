package com.example.clandestinely.ui.ask;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.clandestinely.R;
import com.example.clandestinely.ask.AskFallback;
import com.example.clandestinely.ask.AskPrompt;
import com.example.clandestinely.ask.AskRepository;
import com.example.clandestinely.data.model.Schema;

import java.util.List;
import java.util.Locale;

/** Ask CuacaUM: turns an answer into the text shown on screen, in the app language. */
final class AskFormatter {

    private AskFormatter() {
    }

    /** The main text of an answer bubble. */
    @NonNull
    static String body(@NonNull Context c, @NonNull AskRepository.Answer a) {
        switch (a.kind) {
            case AI:
                return a.text == null ? "" : a.text;
            case OFF_TOPIC:
                return c.getString(R.string.ask_off_topic);
            case NO_WEATHER:
                return c.getString(R.string.ask_no_weather);
            case SUMMARY:
            default:
                return summary(c, a.summary);
        }
    }

    /** The small line under the answer: where it came from and which hours (FR3.5). */
    @NonNull
    static String meta(@NonNull Context c, @NonNull AskRepository.Answer a) {
        switch (a.kind) {
            case AI:
                return a.hoursUsed.isEmpty()
                        ? c.getString(R.string.ask_meta_ai_general)
                        : c.getString(R.string.ask_meta_ai, range(c, a.hoursUsed));
            case SUMMARY:
                return c.getString(R.string.ask_meta_summary, why(c, a.why));
            default:
                return "";
        }
    }

    /** "Looks fine" / "OK with care" / "Better not", or null for general answers. */
    @Nullable
    static String verdict(@NonNull Context c, @NonNull AskRepository.Answer a) {
        if (a.kind != AskRepository.Answer.Kind.AI || a.verdict == null) return null;
        switch (a.verdict) {
            case AskPrompt.VERDICT_GO: return c.getString(R.string.ask_verdict_go);
            case AskPrompt.VERDICT_CAUTION: return c.getString(R.string.ask_verdict_caution);
            case AskPrompt.VERDICT_AVOID: return c.getString(R.string.ask_verdict_avoid);
            default: return null;
        }
    }

    private static String summary(Context c, @Nullable AskFallback.Summary s) {
        if (s == null) return c.getString(R.string.ask_no_weather);
        String aqi = s.maxUsAqi >= 0
                ? c.getString(R.string.ask_aqi_known, s.maxUsAqi)
                : c.getString(R.string.ask_aqi_unknown);
        String numbers = c.getString(R.string.ask_summary, range(c, s.hoursUsed), s.maxRainChancePct,
                String.format(Locale.US, "%.0f", s.maxFeelsLikeC), aqi);
        return numbers + " " + advice(c, s.mostSevere);
    }

    private static String advice(Context c, String state) {
        switch (state) {
            case Schema.STATE_THUNDERSTORM: return c.getString(R.string.ask_advice_thunderstorm);
            case Schema.STATE_HAZE_UNHEALTHY: return c.getString(R.string.ask_advice_haze_unhealthy);
            case Schema.STATE_RAIN: return c.getString(R.string.ask_advice_rain);
            case Schema.STATE_HEAT: return c.getString(R.string.ask_advice_heat);
            case Schema.STATE_HAZE_SENSITIVE: return c.getString(R.string.ask_advice_haze_sensitive);
            case Schema.STATE_UV: return c.getString(R.string.ask_advice_uv);
            default: return c.getString(R.string.ask_advice_normal);
        }
    }

    private static String why(Context c, AskRepository.Answer.Why why) {
        switch (why) {
            case DAILY_LIMIT: return c.getString(R.string.ask_why_limit);
            case FAILED_CHECK: return c.getString(R.string.ask_why_check);
            case STILL_WAITING: return c.getString(R.string.ask_why_waiting);
            default: return c.getString(R.string.ask_why_offline);
        }
    }

    /** "Today 18:00–20:00" or "Today 22:00 – Tomorrow 01:00", from slots like "today 18:00". */
    static String range(Context c, List<String> slots) {
        if (slots.isEmpty()) return "";
        String first = slots.get(0);
        String last = slots.get(slots.size() - 1);
        String firstDay = day(c, first);
        String lastDay = day(c, last);
        String firstTime = time(first);
        String lastTime = time(last);
        if (first.equals(last)) return firstDay + " " + firstTime;
        if (firstDay.equals(lastDay)) return c.getString(R.string.ask_range_same_day, firstDay, firstTime, lastTime);
        return c.getString(R.string.ask_range_two_days, firstDay, firstTime, lastDay, lastTime);
    }

    private static String day(Context c, String slot) {
        return slot.startsWith("tomorrow") ? c.getString(R.string.ask_tomorrow) : c.getString(R.string.ask_today);
    }

    private static String time(String slot) {
        int space = slot.indexOf(' ');
        return space >= 0 ? slot.substring(space + 1) : slot;
    }
}