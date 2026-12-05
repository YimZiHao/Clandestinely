package com.example.clandestinely.route.engine;

/**
 * How much each kind of bad weather makes a path "feel longer" when choosing a route.
 * They plug into the team's formula (PROJECT_PLAN section 5):
 *
 *   cost = distance x (1 + rain x not roofed + heat x (1 - shade) + flood x flood prone + traffic x busy road)
 *
 * Example: with rain = 3, a 100 m open-air path costs as much as 400 m of roofed walkway,
 * so the route finder will happily walk a bit further to stay under a roof.
 * 0 means "ignore this". The team picks the real numbers (see RouteMode).
 */
public final class RouteWeights {

    /** Ignores the weather completely, so the cost is just the distance. */
    public static final RouteWeights NONE = new RouteWeights(0, 0, 0, 0);

    private final double rain;
    private final double heat;
    private final double flood;
    private final double traffic;

    public RouteWeights(double rain, double heat, double flood, double traffic) {
        if (rain < 0 || heat < 0 || flood < 0 || traffic < 0) {
            throw new IllegalArgumentException("Weights can't be negative");
        }
        this.rain = rain;
        this.heat = heat;
        this.flood = flood;
        this.traffic = traffic;
    }

    /** Extra cost for paths with no roof. */
    public double getRain() { return rain; }

    /** Extra cost for paths with no shade (scaled by how unshaded they are). */
    public double getHeat() { return heat; }

    /** Extra cost for paths that flood. */
    public double getFlood() { return flood; }

    /** Extra cost for paths beside busy roads at peak hour. */
    public double getTraffic() { return traffic; }
}
