package com.example.clandestinely.route.engine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.clandestinely.data.model.Schema;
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
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Week 8 (FR4.3): the mode picked from the weather, finding which path a hazard pin is on,
 * and routing around paths with a reported hazard.
 */
public class SmartRoutingTest {

    // ---------- a tiny made-up map ----------
    //
    //            .----- 300 m, roofed, bends ~55 m north -----.
    //           /                                              \
    //          A ---------- 100 ---------- B ---------- 100 ---- C

    private static CampusGraph tinyMap() {
        List<Node> nodes = Arrays.asList(
                new Node("A", "Place A", "core", 3.0, 101.0, true),
                new Node("B", "Place B", "core", 3.0, 101.001, true),
                new Node("C", "Place C", "core", 3.0, 101.002, true));
        List<Edge> edges = Arrays.asList(
                edge("A-B", "A", "B", 100, false, 0.2, Collections.<LatLon>emptyList()),
                edge("B-C", "B", "C", 100, false, 0.2, Collections.<LatLon>emptyList()),
                edge("A-C", "A", "C", 300, true, 0.9, Arrays.asList(
                        new LatLon(3.0, 101.0), new LatLon(3.0005, 101.001), new LatLon(3.0, 101.002))));
        return new CampusGraph("test", nodes, edges);
    }

    private static Edge edge(String id, String from, String to, double metres, Boolean covered, Double shade,
                             List<LatLon> geometry) {
        return new Edge(id, from, to, metres, covered, shade, null, null, null,
                Collections.<Integer, Double>emptyMap(), geometry);
    }

    private static Set<String> set(String... ids) {
        return new HashSet<>(Arrays.asList(ids));
    }

    // ---------- mode from the weather ----------

    @Test
    public void rainAndThunderstormSuggestSheltered() {
        assertEquals(RouteMode.SHELTERED, ModeRecommender.recommend(Arrays.asList(Schema.STATE_RAIN)).getMode());
        ModeRecommender.Recommendation storm = ModeRecommender.recommend(
                Arrays.asList(Schema.STATE_HEAT, Schema.STATE_THUNDERSTORM));
        assertEquals(RouteMode.SHELTERED, storm.getMode());   // the reason shown is the storm, not the heat
        assertEquals(Schema.STATE_THUNDERSTORM, storm.getReason());
    }

    @Test
    public void heatAndUvSuggestSheltered() {
        assertEquals(RouteMode.SHELTERED, ModeRecommender.recommend(Arrays.asList(Schema.STATE_HEAT)).getMode());
        assertEquals(RouteMode.SHELTERED, ModeRecommender.recommend(Arrays.asList(Schema.STATE_UV)).getMode());
    }

    @Test
    public void hazeSuggestsFastestWithAReason() {
        ModeRecommender.Recommendation haze = ModeRecommender.recommend(Arrays.asList(Schema.STATE_HAZE_UNHEALTHY));
        assertEquals(RouteMode.FASTEST, haze.getMode());
        assertEquals(Schema.STATE_HAZE_UNHEALTHY, haze.getReason());
    }

    @Test
    public void fineWeatherSuggestsFastestWithNoReason() {
        for (List<String> states : Arrays.asList(Arrays.asList(Schema.STATE_NORMAL),
                Collections.<String>emptyList(), null)) {
            ModeRecommender.Recommendation fine = ModeRecommender.recommend(states);
            assertEquals(RouteMode.FASTEST, fine.getMode());
            assertNull(fine.getReason());
        }
    }

    // ---------- which path is a hazard pin on ----------

    @Test
    public void pinOnAStraightPathFindsIt() {
        assertEquals("A-B", NearestEdge.find(tinyMap(), 3.0, 101.0005, NearestEdge.HAZARD_RADIUS_M));
    }

    @Test
    public void pinNearABendFindsThePathWithThatShape() {
        // ~11 m from the roofed path's bend, ~44 m from B
        assertEquals("A-C", NearestEdge.find(tinyMap(), 3.0004, 101.001, NearestEdge.HAZARD_RADIUS_M));
    }

    @Test
    public void pinFarFromEveryPathFindsNothing() {
        assertNull(NearestEdge.find(tinyMap(), 3.001, 101.0005, NearestEdge.HAZARD_RADIUS_M));   // ~110 m away
    }

    // ---------- routing around hazards ----------

    @Test
    public void hazardCostOnlyAddsToReportedPaths() {
        CampusGraph map = tinyMap();
        HazardCost cost = new HazardCost(EdgeCost.DISTANCE, set("B-C"));
        assertEquals(100.0, cost.of(map.getEdges().get(0)), 0.001);
        assertEquals(100.0 + HazardCost.PENALTY_M, cost.of(map.getEdges().get(1)), 0.001);
    }

    @Test
    public void goesAroundAReportedHazard() {
        RoutePlanner.Plan plan = RoutePlanner.plan(new RouteFinder(tinyMap()), "A", "C",
                RouteMode.FASTEST, set("B-C"));
        assertEquals(Arrays.asList("A", "C"), plan.getRoute().getNodeIds());
        assertEquals(1, plan.getHazardsAvoided());
        assertEquals(0, plan.getHazardsOnRoute());
    }

    @Test
    public void stillFindsARouteWhenEveryWayHasAHazard() {
        RoutePlanner.Plan plan = RoutePlanner.plan(new RouteFinder(tinyMap()), "A", "C",
                RouteMode.FASTEST, set("A-B", "A-C"));
        assertNotNull(plan.getRoute());
        assertEquals(1, plan.getHazardsOnRoute());
        assertEquals(0, plan.getHazardsAvoided());
    }

    @Test
    public void noHazardsMeansTheNormalRoute() {
        RouteFinder finder = new RouteFinder(tinyMap());
        RoutePlanner.Plan plan = RoutePlanner.plan(finder, "A", "C", RouteMode.SHELTERED, Collections.<String>emptySet());
        assertEquals(finder.find("A", "C", RouteMode.SHELTERED.cost()).getNodeIds(), plan.getRoute().getNodeIds());
        assertEquals(0, plan.getHazardsAvoided());
    }

    // ---------- the real campus graph ----------

    private static CampusGraph realMap() throws Exception {
        try (InputStream in = new FileInputStream("../data/" + GraphRepository.ASSET_NAME)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) != -1) {
                out.write(buffer, 0, n);
            }
            return GraphRepository.parse(new String(out.toByteArray(), "UTF-8"));
        }
    }

    @Test
    public void fsktmToLibraryGoesAroundAHazardInTheMiddle() throws Exception {
        CampusGraph graph = realMap();
        RouteFinder finder = new RouteFinder(graph);
        Route normal = finder.find("FSKTM", "LIB", RouteMode.FASTEST.cost());
        Edge middle = normal.getEdges().get(normal.getEdges().size() / 2);

        RoutePlanner.Plan plan = RoutePlanner.plan(finder, "FSKTM", "LIB", RouteMode.FASTEST, set(middle.getId()));
        assertNotNull(plan.getRoute());
        for (Edge edge : plan.getRoute().getEdges()) {
            assertFalse("should go around " + middle.getId(), edge.getId().equals(middle.getId()));
        }
        assertEquals(1, plan.getHazardsAvoided());
        assertTrue(plan.getRoute().getDistanceM() >= normal.getDistanceM() - 0.001);
    }

    @Test
    public void aPinOnARealPathFindsAPathRightThere() throws Exception {
        CampusGraph graph = realMap();
        Route route = new RouteFinder(graph).find("FSKTM", "LIB", RouteMode.FASTEST.cost());
        Edge middle = route.getEdges().get(route.getEdges().size() / 2);
        List<LatLon> shape = middle.getGeometry();
        LatLon a = shape.get(0);
        LatLon b = shape.get(1);
        double lat = (a.getLat() + b.getLat()) / 2;
        double lon = (a.getLon() + b.getLon()) / 2;
        // The pin sits on this path, so whatever path is found must be (almost) exactly there too.
        String found = NearestEdge.find(graph, lat, lon, 0.5);
        assertNotNull(found);
    }
}
