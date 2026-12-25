package com.example.clandestinely.route.engine;

import com.example.clandestinely.route.model.Edge;

import java.util.Set;

/**
 * Wraps a mode's cost so that paths with an active hazard report cost a lot more
 * (PROJECT_PLAN section 5: "plus a large penalty on edges with an active hazard report").
 * The route finder then goes around them, but if there is no other way it still finds a route.
 */
public final class HazardCost implements EdgeCost {

    /**
     * PLACEHOLDER: a path with a reported hazard counts as this many metres longer.
     * 10 km is longer than any walk across campus, so in practice it means "avoid if at all possible".
     * The team decides the final value.
     */
    public static final double PENALTY_M = 10_000;

    private final EdgeCost base;
    private final Set<String> hazardEdgeIds;

    public HazardCost(EdgeCost base, Set<String> hazardEdgeIds) {
        this.base = base;
        this.hazardEdgeIds = hazardEdgeIds;
    }

    @Override
    public double of(Edge edge) {
        double cost = base.of(edge);
        return hazardEdgeIds.contains(edge.getId()) ? cost + PENALTY_M : cost;
    }
}
