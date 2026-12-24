package com.example.clandestinely.ui.route;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.clandestinely.data.model.HazardReport;
import com.example.clandestinely.data.repository.HazardRepository;
import com.example.clandestinely.route.data.GraphRepository;
import com.example.clandestinely.route.engine.ModeRecommender;
import com.example.clandestinely.route.engine.NearestEdge;
import com.example.clandestinely.route.engine.NearestNode;
import com.example.clandestinely.route.engine.RouteFinder;
import com.example.clandestinely.route.engine.RouteMode;
import com.example.clandestinely.route.engine.RoutePlanner;
import com.example.clandestinely.route.model.CampusGraph;
import com.example.clandestinely.route.model.Route;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The Route screen's "brain". It loads the campus graph once (in the background), remembers
 * which places and route mode the user picked, and finds the route (also in the background).
 * It also remembers where the user left the map (centre and zoom). It is shared with the
 * activity, so all of this survives rotating the phone and switching tabs.
 * Week 8 (FR4.3): until the user taps a mode, the weather picks it, and routes go around
 * paths with an active hazard report.
 * The screen (RouteFragment) only watches it and draws.
 */
public class RouteViewModel extends AndroidViewModel {

    private final MutableLiveData<CampusGraph> graph = new MutableLiveData<>();
    private final MutableLiveData<String> loadError = new MutableLiveData<>();
    private final MutableLiveData<RouteResult> result = new MutableLiveData<>();
    private final MutableLiveData<RouteMode> modeLive = new MutableLiveData<>(RouteMode.FASTEST);
    private final ExecutorService background = Executors.newSingleThreadExecutor();
    private final GraphRepository repository;
    private final HazardRepository hazardRepository = new HazardRepository();

    private volatile CampusGraph loadedGraph;
    private volatile RouteFinder finder;   // ready once the graph has loaded
    private volatile String fromId;
    private volatile boolean fromMyLocation;   // true when From is "My location" (fromId is then the nearest map point)
    private volatile String toId;
    private volatile RouteMode mode = RouteMode.FASTEST;   // the mode button that's picked

    /** False until the user taps a mode themselves. Until then, the weather picks the mode. */
    private volatile boolean userPickedMode;
    private volatile ModeRecommender.Recommendation recommendation = ModeRecommender.recommend(null);

    // Active hazard reports (Ammar's HazardRepository), and the paths they were on last time we looked.
    private ListenerRegistration hazardListener;
    private volatile List<HazardReport> hazardReports = Collections.emptyList();
    private volatile Set<String> lastHazardEdges = Collections.emptySet();

    private Route lastRoute;   // only used on the background thread

    /** True when a newly found route hasn't been zoomed to yet (see takeZoomRequest). */
    private volatile boolean zoomToNewRoute;

    // Where the user left the map. NaN = nothing saved yet, use the default view.
    private double cameraLat = Double.NaN;
    private double cameraLon = Double.NaN;
    private double cameraZoom = Double.NaN;

    public RouteViewModel(@NonNull Application application) {
        super(application);
        repository = new GraphRepository(application);
        loadGraph();
    }

    /** The loaded campus graph (empty until loading finishes). */
    public LiveData<CampusGraph> getGraph() { return graph; }

    /** A message if the graph could not be loaded. */
    public LiveData<String> getLoadError() { return loadError; }

    /** The current route and why it was picked. Nothing until both places are picked. */
    public LiveData<RouteResult> getResult() { return result; }

    /** The mode button that should look picked. Changes when the user taps one, or the weather picks one. */
    public LiveData<RouteMode> getModeLive() { return modeLive; }

    public String getFromId() { return fromId; }
    public String getToId() { return toId; }
    public RouteMode getMode() { return mode; }

    /**
     * Returns true once for each newly found route, then false until the next one. The screen
     * zooms to the route only when this is true, so re-showing the same route (after rotating
     * or coming back to the tab) never moves the user's map.
     */
    public boolean takeZoomRequest() {
        boolean zoom = zoomToNewRoute;
        zoomToNewRoute = false;
        return zoom;
    }

    /** Remembers where the map is centred and how far it's zoomed (called when the screen closes). */
    public void saveCamera(double lat, double lon, double zoom) {
        cameraLat = lat;
        cameraLon = lon;
        cameraZoom = zoom;
    }

    public boolean hasSavedCamera() { return !Double.isNaN(cameraZoom); }
    public double getCameraLat() { return cameraLat; }
    public double getCameraLon() { return cameraLon; }
    public double getCameraZoom() { return cameraZoom; }

    /** Called when the user picks where they're starting. */
    public void setFrom(String placeId) {
        fromId = placeId;
        fromMyLocation = false;
        findRouteIfReady();
    }

    /**
     * "My location" (FR4.1): starts the route from the place or path junction closest to (lat, lon).
     * Returns false (and changes nothing) if the user is more than 300 m from the campus map.
     */
    public boolean setFromMyLocation(double lat, double lon) {
        CampusGraph graph = loadedGraph;
        String nearest = graph == null ? null : NearestNode.find(graph, lat, lon, NearestNode.MY_LOCATION_RADIUS_M);
        if (nearest == null) {
            return false;
        }
        fromId = nearest;
        fromMyLocation = true;
        findRouteIfReady();
        return true;
    }

    /** True when From is "My location" rather than a named place. */
    public boolean isFromMyLocation() { return fromMyLocation; }

    /** Called when the user picks where they're going. */
    public void setTo(String placeId) {
        toId = placeId;
        findRouteIfReady();
    }

    /** Called when the user taps Fastest or Sheltered. From then on the weather no longer picks. */
    public void pickMode(RouteMode newMode) {
        if (newMode == mode) {
            return;   // same button again (e.g. after rotating, or we just checked it ourselves)
        }
        userPickedMode = true;
        mode = newMode;
        modeLive.setValue(newMode);
        findRouteIfReady();
    }

    /** Called with Zi Hao's current weather states (CurrentWeatherStates) whenever they change. */
    public void onWeatherStates(List<String> states) {
        ModeRecommender.Recommendation latest = ModeRecommender.recommend(states);
        if (latest.sameAs(recommendation)) {
            return;
        }
        recommendation = latest;
        if (!userPickedMode && latest.getMode() != mode) {
            mode = latest.getMode();
            modeLive.setValue(mode);
        }
        findRouteIfReady();   // also refreshes the "why this route" line
    }

    /** Starts listening to active hazard reports (call when the screen shows). */
    public void startHazards() {
        if (hazardListener != null) {
            return;
        }
        hazardListener = hazardRepository.listenToActiveReports(new HazardRepository.ReportsListener() {
            @Override
            public void onReports(@NonNull List<HazardReport> reports) {
                hazardReports = reports;
                // Only find the route again if the hazards actually moved to different paths.
                background.execute(() -> {
                    CampusGraph graph = loadedGraph;
                    if (graph != null && !hazardEdges(graph, reports).equals(lastHazardEdges)) {
                        findRouteIfReady();
                    }
                });
            }

            @Override
            public void onError(@NonNull Exception e) {
                // Keep the last reports we had. Routing still works without them.
            }
        });
    }

    /** Stops listening (call when the screen hides). */
    public void stopHazards() {
        if (hazardListener != null) {
            hazardListener.remove();
            hazardListener = null;
        }
    }

    private void loadGraph() {
        background.execute(() -> {
            try {
                CampusGraph loaded = repository.load();
                loadedGraph = loaded;
                finder = new RouteFinder(loaded);
                graph.postValue(loaded);
            } catch (Exception e) {
                loadError.postValue(e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
            }
        });
    }

    /** Finds the route for the picked places and mode, once both places are picked. */
    private void findRouteIfReady() {
        final String from = fromId;
        final String to = toId;
        final boolean startsFromUser = fromMyLocation;
        final RouteMode currentMode = mode;
        final ModeRecommender.Recommendation currentRecommendation = recommendation;
        final List<HazardReport> reports = hazardReports;
        final RouteFinder currentFinder = finder;
        final CampusGraph graph = loadedGraph;
        if (from == null || to == null || currentFinder == null || graph == null) {
            return;
        }
        background.execute(() -> {
            Set<String> hazards = hazardEdges(graph, reports);
            lastHazardEdges = hazards;
            RoutePlanner.Plan plan = RoutePlanner.plan(currentFinder, from, to, currentMode, hazards);
            Route found = plan.getRoute();
            if (!sameRoute(found, lastRoute)) {
                zoomToNewRoute = true;  // a different route: zoom to it once
            }
            lastRoute = found;
            result.postValue(new RouteResult(found, currentMode, currentRecommendation,
                    plan.getHazardsAvoided(), plan.getHazardsOnRoute(), startsFromUser));
        });
    }

    /**
     * The paths that active hazard reports are on. A report that doesn't say which path it's on
     * (the Report form saves only the GPS pin) counts for the closest path within 30 m, if any.
     */
    private static Set<String> hazardEdges(CampusGraph graph, List<HazardReport> reports) {
        long now = System.currentTimeMillis();
        Set<String> edges = new HashSet<>();
        for (HazardReport report : reports) {
            if (!report.isActiveAt(now)) {
                continue;
            }
            String edgeId = report.nearestEdgeId;
            if (edgeId == null && report.location != null) {
                edgeId = NearestEdge.find(graph, report.location.getLatitude(),
                        report.location.getLongitude(), NearestEdge.HAZARD_RADIUS_M);
            }
            if (edgeId != null) {
                edges.add(edgeId);
            }
        }
        return edges;
    }

    private static boolean sameRoute(Route a, Route b) {
        if (a == null || b == null) {
            return a == b;
        }
        return a.getNodeIds().equals(b.getNodeIds());
    }

    @Override
    protected void onCleared() {
        stopHazards();
        background.shutdownNow();
    }
}
