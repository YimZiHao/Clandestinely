package com.example.clandestinely.route.engine;

/**
 * The two route modes the user can pick: Fastest and Sheltered.
 * Sheltered replaced the old Shadiest and Driest modes (team decision, Dec 2026): one mode that
 * keeps you out of both rain and sun, since roofed walkways are usually the shaded ones too.
 * Each mode is just a set of weights for the same formula (see RouteWeights).
 *
 * The weights were picked by trying many values on every pair of the 23 places and taking the
 * point where bigger numbers stop buying much more cover but make walks a lot longer.
 * The numbers and the reasoning are in docs/route_weights.md.
 */
public enum RouteMode {

    /** Shortest walk. Weather is ignored. */
    FASTEST(RouteWeights.NONE),

    /**
     * Prefers roofed and shaded paths: rain = 2, heat = 1. A path with no roof and full sun counts as
     * four times its length; a roofed, fully shaded one counts as just its length.
     */
    SHELTERED(new RouteWeights(2, 1, 0, 0));

    private final RouteWeights weights;
    private final EdgeCost cost;

    RouteMode(RouteWeights weights) {
        this.weights = weights;
        this.cost = new WeightedCost(weights);
    }

    public RouteWeights getWeights() { return weights; }

    /** The cost rule the RouteFinder uses for this mode. */
    public EdgeCost cost() { return cost; }
}
