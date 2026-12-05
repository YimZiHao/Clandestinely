package com.example.clandestinely.ui.route;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.clandestinely.route.data.GraphRepository;
import com.example.clandestinely.route.engine.EdgeCost;
import com.example.clandestinely.route.engine.RouteFinder;
import com.example.clandestinely.route.model.CampusGraph;
import com.example.clandestinely.route.model.Route;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The Route screen's "brain". It loads the campus graph once (in the background), remembers
 * which places the user picked, and finds the route between them (also in the background).
 * It also remembers where the user left the map (centre and zoom). It is shared with the
 * activity, so all of this survives rotating the phone and switching tabs.
 * The screen (RouteFragment) only watches it and draws.
 */
public class RouteViewModel extends AndroidViewModel {

    private final MutableLiveData<CampusGraph> graph = new MutableLiveData<>();
    private final MutableLiveData<String> loadError = new MutableLiveData<>();
    private final MutableLiveData<Route> route = new MutableLiveData<>();
    private final ExecutorService background = Executors.newSingleThreadExecutor();
    private final GraphRepository repository;

    private volatile RouteFinder finder;   // ready once the graph has loaded
    private String fromId;
    private String toId;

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

    /**
     * The current route. Nothing until both places are picked; then a Route,
     * or null if there's no way to walk between them.
     */
    public LiveData<Route> getRoute() { return route; }

    public String getFromId() { return fromId; }
    public String getToId() { return toId; }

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
        findRouteIfReady();
    }

    /** Called when the user picks where they're going. */
    public void setTo(String placeId) {
        toId = placeId;
        findRouteIfReady();
    }

    private void loadGraph() {
        background.execute(() -> {
            try {
                CampusGraph loaded = repository.load();
                finder = new RouteFinder(loaded);
                graph.postValue(loaded);
            } catch (Exception e) {
                loadError.postValue(e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
            }
        });
    }

    /** Week 6: always the Fastest route (EdgeCost.DISTANCE). Week 7 adds Shadiest and Driest. */
    private void findRouteIfReady() {
        final String from = fromId;
        final String to = toId;
        final RouteFinder currentFinder = finder;
        if (from == null || to == null || currentFinder == null) {
            return;
        }
        background.execute(() -> {
            Route found = currentFinder.find(from, to, EdgeCost.DISTANCE);
            zoomToNewRoute = true;      // a new route: zoom to it once
            route.postValue(found);
        });
    }

    @Override
    protected void onCleared() {
        background.shutdownNow();
    }
}
