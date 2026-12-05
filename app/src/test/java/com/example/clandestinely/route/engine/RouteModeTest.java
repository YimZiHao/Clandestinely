package com.example.clandestinely.route.engine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.example.clandestinely.route.data.GraphRepository;
import com.example.clandestinely.route.model.CampusGraph;
import com.example.clandestinely.route.model.Edge;
import com.example.clandestinely.route.model.LatLon;
import com.example.clandestinely.route.model.Node;
import com.example.clandestinely.route.model.Route;

import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Checks the Shadiest and Driest modes (the weighted cost), first on a tiny made-up map,
 * then on the real campus graph. These tests check how the modes behave, not the exact
 * weights, so they keep passing when the team changes the placeholder numbers.
 */
public class RouteModeTest {

    // ---------- a tiny made-up map ----------
    //
    //   A ---100--- B ---100--- C     open air, little shade (0.2)
    //   \_____________300_____/       roofed walkway, lots of shade (0.9)

    private static CampusGraph tinyMap() {
        List<Node> nodes = Arrays.asList(
                new Node("A", "Place A", "core", 3.0, 101.0, true),
                new Node("B", "Place B", "core", 3.0, 101.001, true),
                new Node("C", "Place C", "core", 3.0, 101.002, true));
        List<Edge> edges = Arrays.asList(
                edge("A-B", "A", "B", 100, false, 0.2),
                edge("B-C", "B", "C", 100, false, 0.2),
                edge("A-C", "A", "C", 300, true, 0.9));
        return new CampusGraph("test", nodes, edges);
    }

    private static Edge edge(String id, String from, String to, double metres, Boolean covered, Double shade) {
        return new Edge(id, from, to, metres, covered, shade, null, null, null,
                Collections.<Integer, Double>emptyMap(), Collections.<LatLon>emptyList());
    }

    @Test
    public void fastestTakesTheShortOpenAirWay() {
        Route route = new RouteFinder(tinyMap()).find("A", "C", RouteMode.FASTEST.cost());
        assertNotNull(route);
        assertEquals(Arrays.asList("A", "B", "C"), route.getNodeIds());
    }

    @Test
    public void driestTakesTheLongerRoofedWay() {
        Route route = new RouteFinder(tinyMap()).find("A", "C", RouteMode.DRIEST.cost());
        assertNotNull(route);
        assertEquals(Arrays.asList("A", "C"), route.getNodeIds());
    }

    @Test
    public void shadiestTakesTheLongerShadedWay() {
        Route route = new RouteFinder(tinyMap()).find("A", "C", RouteMode.SHADIEST.cost());
        assertNotNull(route);
        assertEquals(Arrays.asList("A", "C"), route.getNodeIds());
    }

    @Test
    public void noWeightsMeansCostIsJustDistance() {
        Edge open = edge("X-Y", "X", "Y", 120, false, 0.0);
        assertEquals(120.0, new WeightedCost(RouteWeights.NONE).of(open), 0.001);
        assertEquals(120.0, RouteMode.FASTEST.cost().of(open), 0.001);
    }

    @Test
    public void followsTheFormula() {
        // 100 m, no roof, shade 0.25: 100 x (1 + 2 x 1 + 4 x 0.75) = 600
        Edge open = edge("X-Y", "X", "Y", 100, false, 0.25);
        assertEquals(600.0, new WeightedCost(new RouteWeights(2, 4, 0, 0)).of(open), 0.001);
    }

    @Test
    public void unknownRoofAndShadeCountAsNone() {
        Edge unknown = edge("X-Y", "X", "Y", 100, null, null);
        Edge open = edge("X-Y", "X", "Y", 100, false, 0.0);
        WeightedCost cost = new WeightedCost(new RouteWeights(3, 3, 0, 0));
        assertEquals(cost.of(open), cost.of(unknown), 0.001);
    }

    @Test
    public void routeAddsUpRoofedMetresAndAverageShade() {
        Route fastest = new RouteFinder(tinyMap()).find("A", "C", RouteMode.FASTEST.cost());
        Route driest = new RouteFinder(tinyMap()).find("A", "C", RouteMode.DRIEST.cost());
        assertEquals(0.0, fastest.getRoofedDistanceM(), 0.001);
        assertEquals(0.2, fastest.getAverageShade(), 0.001);
        assertEquals(300.0, driest.getRoofedDistanceM(), 0.001);
        assertEquals(0.9, driest.getAverageShade(), 0.001);
    }

    @Test
    public void averageShadeWeighsLongerPathsMore() {
        // 300 m at 0.9 plus 100 m at 0.1 = (270 + 10) / 400 = 0.7
        Route route = new Route("X", "Z", Arrays.asList("X", "Y", "Z"), Arrays.asList(
                edge("X-Y", "X", "Y", 300, true, 0.9),
                edge("Y-Z", "Y", "Z", 100, null, 0.1)));
        assertEquals(0.7, route.getAverageShade(), 0.001);
        assertEquals(300.0, route.getRoofedDistanceM(), 0.001);
    }

    // ---------- the real campus graph ----------

    private static CampusGraph realMap() throws Exception {
        // Unit tests run from the app/ folder.
        try (InputStream in = new FileInputStream("src/main/assets/" + GraphRepository.ASSET_NAME)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) != -1) {
                out.write(buffer, 0, n);
            }
            return GraphRepository.parse(new String(out.toByteArray(), "UTF-8"));
        }
    }

    /** Metres of the route with no known roof. */
    private static double openAirMetres(Route route) {
        double metres = 0;
        for (Edge edge : route.getEdges()) {
            if (!WeightedCost.isRoofed(edge)) {
                metres += edge.getDistanceM();
            }
        }
        return metres;
    }

    /** "Sunny metres": each path's length times how unshaded it is. */
    private static double sunnyMetres(Route route) {
        double metres = 0;
        for (Edge edge : route.getEdges()) {
            metres += edge.getDistanceM() * (1 - WeightedCost.shadeOf(edge));
        }
        return metres;
    }

    @Test
    public void fsktmToMainLibraryDriestIsMoreRoofed() throws Exception {
        RouteFinder finder = new RouteFinder(realMap());
        Route fastest = finder.find("FSKTM", "LIB", RouteMode.FASTEST.cost());
        Route driest = finder.find("FSKTM", "LIB", RouteMode.DRIEST.cost());
        assertNotNull(fastest);
        assertNotNull(driest);
        assertTrue("Driest should walk less in the open",
                openAirMetres(driest) < openAirMetres(fastest));
        assertTrue("Driest can't be shorter than Fastest",
                driest.getDistanceM() >= fastest.getDistanceM() - 0.001);
    }

    /**
     * For every pair of places: the Driest route never has more open-air metres than the Fastest,
     * the Shadiest never has more sunny metres, and neither is shorter than the Fastest.
     * (This is always true for any weights, so it checks the cost and the finder work together.)
     */
    @Test
    public void everyPairBehavesSensibly() throws Exception {
        CampusGraph graph = realMap();
        RouteFinder finder = new RouteFinder(graph);
        List<String> problems = new ArrayList<>();
        for (Node a : graph.getPlaces()) {
            for (Node b : graph.getPlaces()) {
                Route fastest = finder.find(a.getId(), b.getId(), RouteMode.FASTEST.cost());
                Route driest = finder.find(a.getId(), b.getId(), RouteMode.DRIEST.cost());
                Route shadiest = finder.find(a.getId(), b.getId(), RouteMode.SHADIEST.cost());
                String pair = a.getId() + "->" + b.getId();
                if (fastest == null || driest == null || shadiest == null) {
                    problems.add(pair + " has no route");
                    continue;
                }
                if (openAirMetres(driest) > openAirMetres(fastest) + 0.001) {
                    problems.add(pair + " Driest is more open than Fastest");
                }
                if (sunnyMetres(shadiest) > sunnyMetres(fastest) + 0.001) {
                    problems.add(pair + " Shadiest is sunnier than Fastest");
                }
                if (driest.getDistanceM() < fastest.getDistanceM() - 0.001
                        || shadiest.getDistanceM() < fastest.getDistanceM() - 0.001) {
                    problems.add(pair + " a weather route is shorter than Fastest");
                }
            }
        }
        assertTrue("Problems: " + problems, problems.isEmpty());
    }
}
