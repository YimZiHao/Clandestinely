package com.example.clandestinely.route.engine;

import com.example.clandestinely.route.model.Edge;
import com.example.clandestinely.route.model.Route;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Finds the route for a mode while steering around reported hazards, and works out what to say
 * about it: how many hazard paths it went around, and how many it still has to use.
 */
public final class RoutePlanner {

    /** A route plus the hazard facts for the "why this route" line. */
    public static final class Plan {
        private final Route route;
        private final int hazardsAvoided;
        private final int hazardsOnRoute;

        Plan(Route route, int hazardsAvoided, int hazardsOnRoute) {
            this.route = route;
            this.hazardsAvoided = hazardsAvoided;
            this.hazardsOnRoute = hazardsOnRoute;
        }

        /** The route, or null if there's no way to walk between the two places. */
        public Route getRoute() { return route; }

        /** Hazard paths the normal route would have used but this one goes around. */
        public int getHazardsAvoided() { return hazardsAvoided; }

        /** Hazard paths this route still uses, because there was no other way. */
        public int getHazardsOnRoute() { return hazardsOnRoute; }
    }

    private RoutePlanner() { }

    public static Plan plan(RouteFinder finder, String fromId, String toId, RouteMode mode,
                            Set<String> hazardEdgeIds) {
        Set<String> hazards = hazardEdgeIds != null ? hazardEdgeIds : Collections.<String>emptySet();
        if (hazards.isEmpty()) {
            return new Plan(finder.find(fromId, toId, mode.cost()), 0, 0);
        }
        Route route = finder.find(fromId, toId, new HazardCost(mode.cost(), hazards));
        if (route == null) {
            return new Plan(null, 0, 0);
        }
        int onRoute = hazardsOn(route, hazards);
        Route normal = finder.find(fromId, toId, mode.cost());   // the route if nothing was reported
        int avoided = normal == null ? 0 : Math.max(0, hazardsOn(normal, hazards) - onRoute);
        return new Plan(route, avoided, onRoute);
    }

    private static int hazardsOn(Route route, Set<String> hazards) {
        Set<String> used = new HashSet<>();
        for (Edge edge : route.getEdges()) {
            if (hazards.contains(edge.getId())) {
                used.add(edge.getId());
            }
        }
        return used.size();
    }
}
