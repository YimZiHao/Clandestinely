package com.example.clandestinely.route.engine;

/**
 * The three route modes the user can pick (FR4.2): Fastest, Shadiest and Driest.
 * Each mode is just a different set of weights for the same formula (see RouteWeights).
 *
 * PLACEHOLDER WEIGHTS. These numbers are only a starting point so the modes can be tried.
 * The team decides and tunes the real values (PROJECT_PLAN section 5) and writes them up
 * in the report. Changing a number here is all it takes.
 */
public enum RouteMode {

    /** Shortest walk. Weather is ignored. */
    FASTEST(RouteWeights.NONE),

    /** Prefers shaded paths. PLACEHOLDER: heat = 3, everything else 0. */
    SHADIEST(new RouteWeights(0, 3, 0, 0)),

    /** Prefers roofed walkways. PLACEHOLDER: rain = 3, everything else 0. */
    DRIEST(new RouteWeights(3, 0, 0, 0));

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
