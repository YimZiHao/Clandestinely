package com.example.clandestinely.ui.route;

import androidx.annotation.Nullable;

import com.example.clandestinely.route.engine.ModeRecommender;
import com.example.clandestinely.route.engine.RouteMode;
import com.example.clandestinely.route.model.Route;

/** Everything the Route screen shows about one route: the route itself and why it was picked. */
public final class RouteResult {

    @Nullable private final Route route;
    private final RouteMode mode;
    private final ModeRecommender.Recommendation recommendation;
    private final int hazardsAvoided;
    private final int hazardsOnRoute;
    private final boolean fromMyLocation;

    RouteResult(@Nullable Route route, RouteMode mode, ModeRecommender.Recommendation recommendation,
                int hazardsAvoided, int hazardsOnRoute, boolean fromMyLocation) {
        this.route = route;
        this.mode = mode;
        this.recommendation = recommendation;
        this.hazardsAvoided = hazardsAvoided;
        this.hazardsOnRoute = hazardsOnRoute;
        this.fromMyLocation = fromMyLocation;
    }

    /** The route, or null if there's no way to walk between the two places. */
    @Nullable public Route getRoute() { return route; }

    /** The mode this route was found with. */
    public RouteMode getMode() { return mode; }

    /** What the weather suggested when this route was found. */
    public ModeRecommender.Recommendation getRecommendation() { return recommendation; }

    /** Paths with a reported hazard that this route goes around. */
    public int getHazardsAvoided() { return hazardsAvoided; }

    /** Paths with a reported hazard this route still uses, because there was no other way. */
    public int getHazardsOnRoute() { return hazardsOnRoute; }

    /** True when the route starts from "My location" (the map point closest to the user). */
    public boolean isFromMyLocation() { return fromMyLocation; }
}
