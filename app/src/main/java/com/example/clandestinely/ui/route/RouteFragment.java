package com.example.clandestinely.ui.route;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Filter;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.clandestinely.R;
import com.example.clandestinely.data.model.Schema;
import com.example.clandestinely.data.repository.CurrentWeatherStates;
import com.example.clandestinely.data.repository.HazardRepository;
import com.example.clandestinely.ui.report.HazardMarkerManager;
import com.example.clandestinely.route.engine.ModeRecommender;
import com.example.clandestinely.route.engine.RouteMode;
import com.example.clandestinely.route.model.CampusGraph;
import com.example.clandestinely.route.model.Node;
import com.example.clandestinely.route.model.Route;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import org.osmdroid.config.Configuration;
import org.osmdroid.config.IConfigurationProvider;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * M4 Route screen.
 * Week 5: shows the UM campus map with every place and path from campus_graph.json.
 * Week 6: pick From and To, and the Fastest route is drawn with its distance and walking time.
 * Week 7: Fastest / Shadiest / Driest buttons pick the route mode.
 * Week 8: the weather picks the mode until the user taps one, routes go around reported
 * hazards, and a "why this route" line says why.
 * Intan's bottom navigation shows it with: new RouteFragment().
 */
public class RouteFragment extends Fragment {

    private static final GeoPoint UM_CENTRE = new GeoPoint(3.1235, 101.6555);
    private static final double START_ZOOM = 16.0;
    // OpenStreetMap's tile servers ask every app to identify itself honestly.
    private static final String USER_AGENT = "CuacaUM/0.1 (Universiti Malaya WIA2007 student project)";

    private MapView mapView;
    private RouteViewModel viewModel;
    private HazardMarkerManager hazardMarkers;

    public RouteFragment() {
        super(R.layout.fragment_route);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // osmdroid must be configured before its MapView is created.
        IConfigurationProvider config = Configuration.getInstance();
        config.setUserAgentValue(USER_AGENT);
        File base = new File(requireContext().getCacheDir(), "osmdroid");
        config.setOsmdroidBasePath(base);
        config.setOsmdroidTileCache(new File(base, "tiles"));
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ProgressBar progress = view.findViewById(R.id.route_progress);
        TextView errorText = view.findViewById(R.id.route_error);
        View pickerCard = view.findViewById(R.id.route_picker_card);
        MaterialAutoCompleteTextView fromField = view.findViewById(R.id.route_from);
        MaterialAutoCompleteTextView toField = view.findViewById(R.id.route_to);
        TextView resultText = view.findViewById(R.id.route_result);
        TextView whyText = view.findViewById(R.id.route_why);
        MaterialButtonToggleGroup modeGroup = view.findViewById(R.id.route_mode_group);

        mapView = view.findViewById(R.id.campus_map);
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.NEVER);
        hazardMarkers = new HazardMarkerManager(requireContext(), mapView, new HazardRepository());

        // Intan's "+" button opens the Report tab.
        view.findViewById(R.id.route_add_hazard).setOnClickListener(v -> {
            BottomNavigationView nav = requireActivity().findViewById(R.id.bottom_nav);
            nav.setSelectedItemId(R.id.nav_report);
        });

        // Shared with the activity, so the picks, route and map position survive rotation and tab switches.
        viewModel = new ViewModelProvider(requireActivity()).get(RouteViewModel.class);
        if (viewModel.hasSavedCamera()) {
            mapView.getController().setZoom(viewModel.getCameraZoom());
            mapView.getController().setCenter(new GeoPoint(viewModel.getCameraLat(), viewModel.getCameraLon()));
        } else {
            mapView.getController().setZoom(START_ZOOM);
            mapView.getController().setCenter(UM_CENTRE);
        }

        // The mode buttons. Show the saved mode first, then listen, so coming back doesn't re-run the route.
        modeGroup.check(buttonFor(viewModel.getMode()));
        modeGroup.addOnButtonCheckedListener((group, buttonId, isChecked) -> {
            if (isChecked) {
                viewModel.pickMode(modeFor(buttonId));   // does nothing if it's already the mode
            }
        });
        // When the weather picks a mode, move the button to it.
        viewModel.getModeLive().observe(getViewLifecycleOwner(), mode -> modeGroup.check(buttonFor(mode)));

        // Zi Hao's weather states (e.g. ["rain"]) decide the suggested mode.
        CurrentWeatherStates.get().observe(getViewLifecycleOwner(), viewModel::onWeatherStates);

        // 1. When the map data is loaded: draw it and fill the two pickers.
        viewModel.getGraph().observe(getViewLifecycleOwner(), graph -> {
            progress.setVisibility(View.GONE);
            CampusMapRenderer.draw(mapView, graph);
            hazardMarkers.refresh();   // Intan's hazard pins go on top after each redraw
            List<Node> places = placesByName(graph);
            setUpPicker(fromField, places, viewModel::setFrom);
            setUpPicker(toField, places, viewModel::setTo);
            showPicked(fromField, graph, viewModel.getFromId());   // keeps the picks after rotating
            showPicked(toField, graph, viewModel.getToId());
            pickerCard.setVisibility(View.VISIBLE);
        });

        // 2. When a route is found: draw it, say how long it is and why it was picked.
        //    Only a NEW route moves the camera; showing the same route again leaves the map where the user put it.
        viewModel.getResult().observe(getViewLifecycleOwner(), result -> {
            Route route = result.getRoute();
            CampusGraph graph = viewModel.getGraph().getValue();
            if (graph != null) {
                CampusMapRenderer.showRoute(mapView, graph, route);
                if (viewModel.takeZoomRequest()) {
                    CampusMapRenderer.zoomToRoute(mapView, graph, route);
                }
            }
            resultText.setText(describe(result));
            String why = explain(result);
            whyText.setText(why);
            whyText.setVisibility(why.isEmpty() ? View.GONE : View.VISIBLE);
        });

        viewModel.getLoadError().observe(getViewLifecycleOwner(), message -> {
            progress.setVisibility(View.GONE);
            errorText.setText(getString(R.string.route_load_failed, message));
            errorText.setVisibility(View.VISIBLE);
        });
    }

    /**
     * The words under the pickers, e.g.
     * "Fastest: 1,295 m · about 16 min walk",
     * "Driest: 1,418 m · about 18 min walk · 695 m roofed" or
     * "Shadiest: 1,394 m · about 17 min walk · 54% shade".
     */
    private String describe(RouteResult result) {
        Route route = result.getRoute();
        if (route == null) {
            return getString(R.string.route_not_found);
        }
        if (route.getEdges().isEmpty()) {
            return getString(R.string.route_same_place);
        }
        RouteMode mode = result.getMode();
        String text = getString(R.string.route_result, getString(nameOf(mode)),
                metres(route.getDistanceM()), route.getWalkingMinutes());
        switch (mode) {
            case DRIEST:
                return getString(R.string.route_result_roofed, text, metres(route.getRoofedDistanceM()));
            case SHADIEST:
                return getString(R.string.route_result_shade, text,
                        (int) Math.round(route.getAverageShade() * 100));
            default:
                return text;
        }
    }

    /**
     * The "why this route" line, e.g.
     * "Driest because it's raining · Goes around 1 reported hazard" or
     * "The weather suggests Shadiest, because it's very hot" (when the user picked another mode).
     * Empty when there's nothing to say.
     */
    private String explain(RouteResult result) {
        Route route = result.getRoute();
        if (route == null || route.getEdges().isEmpty()) {
            return "";
        }
        List<String> parts = new ArrayList<>();
        ModeRecommender.Recommendation suggested = result.getRecommendation();
        int reason = reasonText(suggested.getReason());
        if (reason != 0) {
            if (suggested.getMode() == result.getMode()) {
                parts.add(getString(R.string.route_why_weather, getString(nameOf(result.getMode())), getString(reason)));
            } else {
                parts.add(getString(R.string.route_why_suggest, getString(nameOf(suggested.getMode())), getString(reason)));
            }
        } else if (result.getMode() == RouteMode.FASTEST) {
            parts.add(getString(R.string.route_why_fine));
        }
        int avoided = result.getHazardsAvoided();
        if (avoided > 0) {
            parts.add(getResources().getQuantityString(R.plurals.route_why_avoided, avoided, avoided));
        }
        int passed = result.getHazardsOnRoute();
        if (passed > 0) {
            parts.add(getResources().getQuantityString(R.plurals.route_why_passes, passed, passed));
        }
        StringBuilder text = new StringBuilder();
        for (String part : parts) {
            if (text.length() > 0) {
                text.append(" · ");
            }
            text.append(part);
        }
        return text.toString();
    }

    /** The words for a weather state, e.g. "it's raining". 0 if there's nothing to say. */
    private static int reasonText(@Nullable String state) {
        if (state == null) return 0;
        switch (state) {
            case Schema.STATE_THUNDERSTORM:   return R.string.route_reason_thunderstorm;
            case Schema.STATE_RAIN:           return R.string.route_reason_rain;
            case Schema.STATE_HEAT:           return R.string.route_reason_heat;
            case Schema.STATE_UV:             return R.string.route_reason_uv;
            case Schema.STATE_HAZE_SENSITIVE:
            case Schema.STATE_HAZE_UNHEALTHY: return R.string.route_reason_haze;
            default:                          return 0;
        }
    }

    /** e.g. 1294.6 becomes "1,295". */
    private static String metres(double metres) {
        return String.format(Locale.getDefault(), "%,d", Math.round(metres));
    }

    private static int nameOf(RouteMode mode) {
        switch (mode) {
            case SHADIEST: return R.string.route_mode_shadiest;
            case DRIEST:   return R.string.route_mode_driest;
            default:       return R.string.route_mode_fastest;
        }
    }

    private static int buttonFor(RouteMode mode) {
        switch (mode) {
            case SHADIEST: return R.id.route_mode_shadiest;
            case DRIEST:   return R.id.route_mode_driest;
            default:       return R.id.route_mode_fastest;
        }
    }

    private static RouteMode modeFor(int buttonId) {
        if (buttonId == R.id.route_mode_shadiest) return RouteMode.SHADIEST;
        if (buttonId == R.id.route_mode_driest) return RouteMode.DRIEST;
        return RouteMode.FASTEST;
    }

    /** The 23 named places, sorted A to Z by name, for the pickers. */
    private static List<Node> placesByName(CampusGraph graph) {
        List<Node> places = new ArrayList<>(graph.getPlaces());
        Collections.sort(places, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        return places;
    }

    /** Fills one picker with place names and tells the ViewModel which place was chosen. */
    private void setUpPicker(MaterialAutoCompleteTextView field, List<Node> places, Consumer<String> onPick) {
        List<String> names = new ArrayList<>();
        for (Node place : places) {
            names.add(place.getName());
        }
        field.setAdapter(new ShowAllAdapter(requireContext(), names));
        field.setOnItemClickListener((parent, item, position, id) -> onPick.accept(places.get(position).getId()));
    }

    /** Puts an already-picked place's name back into a picker (e.g. after rotating the phone). */
    private static void showPicked(MaterialAutoCompleteTextView field, CampusGraph graph, @Nullable String placeId) {
        Node place = placeId == null ? null : graph.getNode(placeId);
        if (place != null) {
            field.setText(place.getName(), false);   // false = don't filter the list
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        if (hazardMarkers != null) hazardMarkers.start();
        if (viewModel != null) viewModel.startHazards();
    }

    @Override
    public void onStop() {
        if (hazardMarkers != null) hazardMarkers.stop();
        if (viewModel != null) viewModel.stopHazards();
        super.onStop();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
        }
    }

    @Override
    public void onPause() {
        if (mapView != null) {
            mapView.onPause();
        }
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        if (mapView != null) {
            // Remember where the user left the map, for when they come back.
            viewModel.saveCamera(mapView.getMapCenter().getLatitude(),
                    mapView.getMapCenter().getLongitude(), mapView.getZoomLevelDouble());
            mapView.onDetach();
            mapView = null;
        }
        hazardMarkers = null;
        super.onDestroyView();
    }

    /**
     * A list adapter that always shows every place. (The normal one hides everything that
     * doesn't match the text already in the box, so after one pick you'd only see that one.)
     */
    private static final class ShowAllAdapter extends ArrayAdapter<String> {
        private final List<String> items;

        ShowAllAdapter(Context context, List<String> items) {
            super(context, android.R.layout.simple_list_item_1, items);
            this.items = items;
        }

        @NonNull
        @Override
        public Filter getFilter() {
            return new Filter() {
                @Override
                protected FilterResults performFiltering(CharSequence constraint) {
                    FilterResults results = new FilterResults();
                    results.values = items;
                    results.count = items.size();
                    return results;
                }

                @Override
                protected void publishResults(CharSequence constraint, FilterResults results) {
                    notifyDataSetChanged();
                }
            };
        }
    }
}
