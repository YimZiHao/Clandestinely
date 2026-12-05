package com.example.clandestinely.route.engine;

import com.example.clandestinely.route.model.Edge;

/**
 * The weather-aware cost from PROJECT_PLAN section 5:
 *
 *   cost = distance x (1 + rain x not roofed + heat x (1 - shade) + flood x flood prone + traffic x busy road)
 *
 * Some paths have "not known yet" (null) values. How we treat them (the team can change this):
 * - roof or shade unknown: assume there is none, so we never promise shelter nobody has checked.
 * - flood or traffic unknown: assume it's fine, so we only avoid problems someone has recorded.
 */
public final class WeightedCost implements EdgeCost {

    private final RouteWeights weights;

    public WeightedCost(RouteWeights weights) {
        this.weights = weights;
    }

    @Override
    public double of(Edge edge) {
        double extra = weights.getRain() * (isRoofed(edge) ? 0 : 1)
                + weights.getHeat() * (1 - shadeOf(edge))
                + weights.getFlood() * (Boolean.TRUE.equals(edge.getFloodProne()) ? 1 : 0)
                + weights.getTraffic() * (Boolean.TRUE.equals(edge.getTrafficPeak()) ? 1 : 0);
        return edge.getDistanceM() * (1 + extra);
    }

    /** True only if we know the path is roofed. */
    static boolean isRoofed(Edge edge) {
        return Boolean.TRUE.equals(edge.getCovered());
    }

    /** How shaded the path is, from 0 (full sun) to 1 (fully shaded). Unknown counts as 0. */
    static double shadeOf(Edge edge) {
        Double shade = edge.getShadeScore();
        if (shade == null) {
            return 0;
        }
        return Math.max(0, Math.min(1, shade));
    }
}
