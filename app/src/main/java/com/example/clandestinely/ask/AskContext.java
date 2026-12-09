package com.example.clandestinely.ask;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.clandestinely.data.model.CurrentWeather;
import com.example.clandestinely.data.model.HourlyWeather;
import com.example.clandestinely.data.weather.WeatherClassifier;
import com.example.clandestinely.tips.ai.AiTipPrompt;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Ask CuacaUM (M3b): everything one question is answered from, the "context pack".
 * Built fresh for every question, so the AI always sees the latest data:
 *
 * - weather: current conditions + the next 24 hours (M1, refreshed every time the app opens)
 * - hazards: active hazard reports (M5, live from Firestore, they expire on their own)
 * - campus notes: a short daily note the team updates in Firestore (ai_context/campus_notes)
 * - profile: health sensitivities and saved places (M6, stored on the phone)
 * - the last 2 questions and answers, so follow-ups like "what about tomorrow?" work
 *
 * No name, email, user ID or GPS position is ever included.
 */
public final class AskContext {

    /** Hours of forecast sent to Gemini (current hour + the next 23). */
    public static final int FORECAST_HOURS = 24;
    /** How many earlier questions and answers are sent for follow-ups. */
    public static final int EARLIER_TURNS = 2;

    /** One forecast hour, as the AI sees it. {@link #slot} is the label it must quote back. */
    public static final class Hour {
        /** e.g. "today 18:00" or "tomorrow 07:00". */
        public final String slot;
        public final int hourOfDay;
        public final boolean tomorrow;
        public final String condition;
        public final double feelsLikeC;
        public final int rainChancePct;
        /** -1 if unknown. */
        public final int usAqi;
        /** Weather states for this hour, from M1's WeatherClassifier (e.g. ["rain"]). */
        public final List<String> states;

        public Hour(String slot, int hourOfDay, boolean tomorrow, String condition, double feelsLikeC,
                    int rainChancePct, int usAqi, List<String> states) {
            this.slot = slot;
            this.hourOfDay = hourOfDay;
            this.tomorrow = tomorrow;
            this.condition = condition;
            this.feelsLikeC = feelsLikeC;
            this.rainChancePct = rainChancePct;
            this.usAqi = usAqi;
            this.states = Collections.unmodifiableList(states);
        }
    }

    /** An active hazard report, described by the nearest named campus place. */
    public static final class Hazard {
        public final String category;      // flood, fallen_tree, blocked_drain, other
        public final String near;          // e.g. "Main Library", or "campus" if none is close
        public final int minutesLeft;      // until the report expires

        public Hazard(String category, String near, int minutesLeft) {
            this.category = category;
            this.near = near;
            this.minutesLeft = minutesLeft;
        }
    }

    /** An earlier question and the answer shown for it. */
    public static final class Turn {
        public final String question;
        public final String answer;

        public Turn(String question, String answer) {
            this.question = question;
            this.answer = answer;
        }
    }

    public final String question;
    /** "en" or "ms". */
    public final String language;
    /** Malaysia time, "HH:mm". */
    public final String localTime;
    /** How old the weather data is, in minutes. -1 if unknown. */
    public final int dataAgeMinutes;
    @Nullable public final CurrentWeather now;
    public final List<Hour> hours;
    public final List<String> sensitivities;
    public final List<String> savedPlaces;
    public final List<Hazard> hazards;
    /** Today's campus notes, or null if there are none or they're out of date. */
    @Nullable public final String campusNotes;
    /** The date the notes were written ("2026-12-09"), or null. */
    @Nullable public final String campusNotesDate;
    public final List<Turn> earlier;

    public AskContext(@NonNull String question, @NonNull String language, @NonNull String localTime,
                      int dataAgeMinutes, @Nullable CurrentWeather now, @NonNull List<Hour> hours,
                      @NonNull List<String> sensitivities, @NonNull List<String> savedPlaces,
                      @NonNull List<Hazard> hazards, @Nullable String campusNotes,
                      @Nullable String campusNotesDate, @NonNull List<Turn> earlier) {
        this.question = question;
        this.language = "ms".equals(language) ? "ms" : "en";
        this.localTime = localTime;
        this.dataAgeMinutes = dataAgeMinutes;
        this.now = now;
        this.hours = Collections.unmodifiableList(new ArrayList<>(hours));
        this.sensitivities = Collections.unmodifiableList(new ArrayList<>(sensitivities));
        this.savedPlaces = Collections.unmodifiableList(new ArrayList<>(savedPlaces));
        this.hazards = Collections.unmodifiableList(new ArrayList<>(hazards));
        this.campusNotes = campusNotes;
        this.campusNotesDate = campusNotesDate;
        int from = Math.max(0, earlier.size() - EARLIER_TURNS);
        this.earlier = Collections.unmodifiableList(new ArrayList<>(earlier.subList(from, earlier.size())));
    }

    /** All the slot labels the AI may quote in hours_used. */
    @NonNull
    public List<String> slots() {
        List<String> list = new ArrayList<>();
        for (Hour h : hours) list.add(h.slot);
        return list;
    }

    /** The hour with this slot label, or null. */
    @Nullable
    public Hour hour(String slot) {
        for (Hour h : hours) {
            if (h.slot.equals(slot)) return h;
        }
        return null;
    }

    /**
     * Turns M1's hourly rows into {@link Hour}s: from the current hour, at most FORECAST_HOURS.
     * @param today the local date of today, "yyyy-MM-dd"
     */
    @NonNull
    public static List<Hour> hoursFrom(@Nullable List<HourlyWeather> hourly, @NonNull String today) {
        List<Hour> result = new ArrayList<>();
        if (hourly == null) return result;
        int start = -1;
        for (int i = 0; i < hourly.size(); i++) {
            if (hourly.get(i).isCurrentHour) {
                start = i;
                break;
            }
        }
        if (start < 0) return result;
        for (int i = start; i < hourly.size() && result.size() < FORECAST_HOURS; i++) {
            HourlyWeather h = hourly.get(i);
            if (h.time == null || h.time.length() < 16) continue;
            String date = h.time.substring(0, 10);
            String clock = h.time.substring(11, 16);
            int hourOfDay;
            try {
                hourOfDay = Integer.parseInt(h.time.substring(11, 13));
            } catch (NumberFormatException e) {
                continue;
            }
            boolean tomorrow = date.compareTo(today) > 0;
            if (date.compareTo(today) < 0) continue;      // shouldn't happen, but never send the past
            String slot = (tomorrow ? "tomorrow " : "today ") + clock;
            CurrentWeather asCurrent = new CurrentWeather(h.temperature, h.apparent_temperature,
                    h.humidity, h.precipitation_probability, h.usAqi, h.weather_code, 0L);
            result.add(new Hour(slot, hourOfDay, tomorrow, AiTipPrompt.condition(h.weather_code),
                    Math.round(h.apparent_temperature * 10.0) / 10.0, h.precipitation_probability,
                    h.usAqi, WeatherClassifier.classify(asCurrent)));
        }
        return result;
    }
}