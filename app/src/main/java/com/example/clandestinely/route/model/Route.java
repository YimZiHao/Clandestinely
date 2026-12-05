package com.example.clandestinely.route.model;

import java.util.Collections;
import java.util.List;

/**
 * One walking route found by the RouteFinder: the places/junctions it passes through,
 * in order, and the path segments (edges) walked between them.
 */
public final class Route {

    /**
     * Average walking speed used for the time estimate: 80 m per minute (about 4.8 km/h).
     * This is an assumption the team can change.
     */
    public static final double WALKING_METRES_PER_MINUTE = 80.0;

    private final String fromId;
    private final String toId;
    private final List<String> nodeIds;
    private final List<Edge> edges;
    private final double distanceM;
    private final double roofedM;
    private final double averageShade;

    public Route(String fromId, String toId, List<String> nodeIds, List<Edge> edges) {
        this.fromId = fromId;
        this.toId = toId;
        this.nodeIds = Collections.unmodifiableList(nodeIds);
        this.edges = Collections.unmodifiableList(edges);
        double total = 0;
        double roofed = 0;
        double shadeTimesMetres = 0;
        for (Edge edge : edges) {
            total += edge.getDistanceM();
            if (Boolean.TRUE.equals(edge.getCovered())) {
                roofed += edge.getDistanceM();
            }
            if (edge.getShadeScore() != null) {   // unknown shade counts as 0
                shadeTimesMetres += edge.getDistanceM() * Math.max(0, Math.min(1, edge.getShadeScore()));
            }
        }
        this.distanceM = total;
        this.roofedM = roofed;
        this.averageShade = total > 0 ? shadeTimesMetres / total : 0;
    }

    public String getFromId() { return fromId; }
    public String getToId() { return toId; }

    /** Every node on the way, from start to destination (start and destination included). */
    public List<String> getNodeIds() { return nodeIds; }

    /** Every path segment walked, in order. Empty if start and destination are the same. */
    public List<Edge> getEdges() { return edges; }

    /** Total walking distance in metres. */
    public double getDistanceM() { return distanceM; }

    /** How many of those metres are under a roof we know about. */
    public double getRoofedDistanceM() { return roofedM; }

    /**
     * How shaded the route is overall, from 0 (full sun) to 1 (fully shaded).
     * Longer paths count more, e.g. 300 m at 0.9 plus 100 m at 0.1 gives 0.7.
     * Paths with unknown shade count as 0.
     */
    public double getAverageShade() { return averageShade; }

    /** Estimated walking time in whole minutes (at least 1 for any real walk). */
    public int getWalkingMinutes() {
        if (edges.isEmpty()) {
            return 0;
        }
        return (int) Math.max(1, Math.round(distanceM / WALKING_METRES_PER_MINUTE));
    }
}
