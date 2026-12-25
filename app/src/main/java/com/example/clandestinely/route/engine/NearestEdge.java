package com.example.clandestinely.route.engine;

import com.example.clandestinely.route.model.CampusGraph;
import com.example.clandestinely.route.model.Edge;
import com.example.clandestinely.route.model.LatLon;
import com.example.clandestinely.route.model.Node;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds which campus path a GPS point (e.g. a hazard report's pin) is on.
 * The Report form saves only the pin, so routing works out the path itself, using the
 * team's rule from the Firestore schema: the closest path within 30 m, or none.
 */
public final class NearestEdge {

    /** The team's rule (Firestore schema 4.2): a hazard counts for a path within 30 m of it. */
    public static final double HAZARD_RADIUS_M = 30;

    private static final double METRES_PER_DEGREE_LAT = 110_540;
    private static final double METRES_PER_DEGREE_LON_AT_EQUATOR = 111_320;

    private NearestEdge() { }

    /** The id of the path closest to (lat, lon), or null if none is within maxMetres. */
    public static String find(CampusGraph graph, double lat, double lon, double maxMetres) {
        double lonScale = METRES_PER_DEGREE_LON_AT_EQUATOR * Math.cos(Math.toRadians(lat));
        String bestId = null;
        double best = maxMetres;
        for (Edge edge : graph.getEdges()) {
            List<double[]> points = shapeOf(edge, graph);
            for (int i = 1; i < points.size(); i++) {
                // Work in metres, with (lat, lon) at (0, 0). Fine over a campus-sized area.
                double ax = (points.get(i - 1)[1] - lon) * lonScale;
                double ay = (points.get(i - 1)[0] - lat) * METRES_PER_DEGREE_LAT;
                double bx = (points.get(i)[1] - lon) * lonScale;
                double by = (points.get(i)[0] - lat) * METRES_PER_DEGREE_LAT;
                double d = distanceToSegment(ax, ay, bx, by);
                if (d <= best) {
                    best = d;
                    bestId = edge.getId();
                }
            }
        }
        return bestId;
    }

    /** Distance from (0, 0) to the line segment A-B. */
    static double distanceToSegment(double ax, double ay, double bx, double by) {
        double dx = bx - ax;
        double dy = by - ay;
        double lengthSquared = dx * dx + dy * dy;
        double t = lengthSquared == 0 ? 0 : -(ax * dx + ay * dy) / lengthSquared;
        t = Math.max(0, Math.min(1, t));   // stay between A and B
        double x = ax + t * dx;
        double y = ay + t * dy;
        return Math.sqrt(x * x + y * y);
    }

    /** The path's real shape, or a straight line between its two ends if it has none. */
    private static List<double[]> shapeOf(Edge edge, CampusGraph graph) {
        List<double[]> points = new ArrayList<>();
        for (LatLon p : edge.getGeometry()) {
            points.add(new double[] {p.getLat(), p.getLon()});
        }
        if (points.size() < 2) {
            points.clear();
            Node from = graph.getNode(edge.getFrom());
            Node to = graph.getNode(edge.getTo());
            if (from != null && to != null) {
                points.add(new double[] {from.getLat(), from.getLon()});
                points.add(new double[] {to.getLat(), to.getLon()});
            }
        }
        return points;
    }
}
