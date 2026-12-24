package com.example.clandestinely.route.engine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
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
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** "My location" (FR4.1): starting a route from the point on the map closest to the user. */
public class MyLocationTest {

    private static CampusGraph tinyMap() {
        List<Node> nodes = Arrays.asList(
                new Node("A", "Place A", "core", 3.0, 101.0, true),
                new Node("J001", "", "junction", 3.0, 101.001, true),
                new Node("C", "Place C", "core", 3.0, 101.002, true));
        List<Edge> edges = Arrays.asList(
                new Edge("A-J001", "A", "J001", 111, false, 0.5, null, null, null,
                        Collections.<Integer, Double>emptyMap(), Collections.<LatLon>emptyList()),
                new Edge("C-J001", "J001", "C", 111, false, 0.5, null, null, null,
                        Collections.<Integer, Double>emptyMap(), Collections.<LatLon>emptyList()));
        return new CampusGraph("test", nodes, edges);
    }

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
    public void picksTheClosestPointIncludingJunctions() {
        // ~22 m from the junction, ~89 m from A
        assertEquals("J001", NearestNode.find(tinyMap(), 3.0, 101.0008, NearestNode.MY_LOCATION_RADIUS_M));
        // right on top of C
        assertEquals("C", NearestNode.find(tinyMap(), 3.0, 101.002, NearestNode.MY_LOCATION_RADIUS_M));
    }

    @Test
    public void tooFarFromTheMapGivesNothing() {
        // ~1.1 km north of the map
        assertNull(NearestNode.find(tinyMap(), 3.01, 101.001, NearestNode.MY_LOCATION_RADIUS_M));
    }

    @Test
    public void aRouteCanStartFromAJunction() {
        Route route = new RouteFinder(tinyMap()).find("J001", "C", RouteMode.FASTEST.cost());
        assertNotNull(route);
        assertEquals(Arrays.asList("J001", "C"), route.getNodeIds());
    }

    @Test
    public void standingNearTheLibraryStartsNearTheLibrary() throws Exception {
        CampusGraph graph = realMap();
        Node library = graph.getNode("LIB");
        // ~30 m east of the library pin
        String start = NearestNode.find(graph, library.getLat(), library.getLon() + 0.00027,
                NearestNode.MY_LOCATION_RADIUS_M);
        assertNotNull(start);
        Route toLibrary = new RouteFinder(graph).find(start, "LIB", RouteMode.FASTEST.cost());
        assertNotNull(toLibrary);
        assertTrue("should be a short walk, was " + toLibrary.getDistanceM(), toLibrary.getDistanceM() < 300);
    }

    @Test
    public void offCampusGivesNothing() throws Exception {
        // Mid Valley Megamall, about 3 km from UM
        assertNull(NearestNode.find(realMap(), 3.1185, 101.6770, NearestNode.MY_LOCATION_RADIUS_M));
    }
}
