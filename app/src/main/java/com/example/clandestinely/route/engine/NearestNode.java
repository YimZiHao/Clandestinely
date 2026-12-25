package com.example.clandestinely.route.engine;

import com.example.clandestinely.route.model.CampusGraph;
import com.example.clandestinely.route.model.Node;

/**
 * Finds the point on the campus map (a place or a path junction) closest to a GPS position,
 * so "My location" can start a route from where the user is standing (FR4.1).
 */
public final class NearestNode {

    /**
     * How far from the map the user can be and still start from "My location". Junctions on our
     * paths are much closer together than this, so anyone on campus is well inside it; further away
     * means they're probably off campus, and a route from there would be misleading.
     */
    public static final double MY_LOCATION_RADIUS_M = 300;

    private static final double METRES_PER_DEGREE_LAT = 110_540;
    private static final double METRES_PER_DEGREE_LON_AT_EQUATOR = 111_320;

    private NearestNode() { }

    /** The id of the place or junction closest to (lat, lon), or null if none is within maxMetres. */
    public static String find(CampusGraph graph, double lat, double lon, double maxMetres) {
        double lonScale = METRES_PER_DEGREE_LON_AT_EQUATOR * Math.cos(Math.toRadians(lat));
        String bestId = null;
        double best = maxMetres;
        for (Node node : graph.getNodes()) {
            double dx = (node.getLon() - lon) * lonScale;
            double dy = (node.getLat() - lat) * METRES_PER_DEGREE_LAT;
            double d = Math.sqrt(dx * dx + dy * dy);
            if (d <= best) {
                best = d;
                bestId = node.getId();
            }
        }
        return bestId;
    }
}
