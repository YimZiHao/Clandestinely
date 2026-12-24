package com.example.clandestinely.route.engine;

import com.example.clandestinely.data.model.Schema;

import java.util.Collection;

/**
 * Picks a route mode from the current weather (FR4.3), using Zi Hao's weather states
 * (Schema.STATE_..., shared through CurrentWeatherStates).
 *
 * PLACEHOLDER RULES. The team decides the final ones (PROJECT_PLAN section 5):
 * - thunderstorm or rain: Driest (stay under roofs)
 * - heat or high UV: Shadiest (stay in the shade)
 * - haze: Fastest (spend the least time outside)
 * - anything else: Fastest
 * Wet weather wins over heat, because getting soaked is worse than getting warm.
 */
public final class ModeRecommender {

    /** What we suggest, and the weather state that decided it (null when the weather is fine). */
    public static final class Recommendation {
        private final RouteMode mode;
        private final String reason;

        Recommendation(RouteMode mode, String reason) {
            this.mode = mode;
            this.reason = reason;
        }

        public RouteMode getMode() { return mode; }

        /** One of the Schema.STATE_ values, or null when there's no weather to avoid. */
        public String getReason() { return reason; }

        public boolean sameAs(Recommendation other) {
            return other != null && mode == other.mode
                    && (reason == null ? other.reason == null : reason.equals(other.reason));
        }
    }

    private ModeRecommender() { }

    public static Recommendation recommend(Collection<String> states) {
        if (states != null) {
            if (states.contains(Schema.STATE_THUNDERSTORM)) return new Recommendation(RouteMode.DRIEST, Schema.STATE_THUNDERSTORM);
            if (states.contains(Schema.STATE_RAIN)) return new Recommendation(RouteMode.DRIEST, Schema.STATE_RAIN);
            if (states.contains(Schema.STATE_HEAT)) return new Recommendation(RouteMode.SHADIEST, Schema.STATE_HEAT);
            if (states.contains(Schema.STATE_UV)) return new Recommendation(RouteMode.SHADIEST, Schema.STATE_UV);
            if (states.contains(Schema.STATE_HAZE_UNHEALTHY)) return new Recommendation(RouteMode.FASTEST, Schema.STATE_HAZE_UNHEALTHY);
            if (states.contains(Schema.STATE_HAZE_SENSITIVE)) return new Recommendation(RouteMode.FASTEST, Schema.STATE_HAZE_SENSITIVE);
        }
        return new Recommendation(RouteMode.FASTEST, null);
    }
}
