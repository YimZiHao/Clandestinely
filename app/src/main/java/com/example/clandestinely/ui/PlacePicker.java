package com.example.clandestinely.ui;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.clandestinely.route.data.GraphRepository;
import com.example.clandestinely.route.model.CampusGraph;
import com.example.clandestinely.route.model.Node;
import com.example.clandestinely.ui.settings.SavedLocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PlacePicker {

    /** One background thread for loading the places, reused on every tap. */
    private static final ExecutorService LOADER = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    /** The sorted places, kept after the first load: campus_graph.json is big and doesn't change. */
    private static volatile List<Node> cachedPlaces;

    public interface OnPicked {
        void onPicked(SavedLocation location);
    }

    /** Loads the campus places (off the main thread) and shows a searchable list. */
    public static void show(Fragment fragment, OnPicked callback) {
        if (cachedPlaces != null) {
            showDialog(fragment, cachedPlaces, callback);
            return;
        }
        Context context = fragment.requireContext().getApplicationContext();

        LOADER.execute(() -> {
            List<Node> places;
            try {
                CampusGraph graph = new GraphRepository(context).load();
                places = new ArrayList<>(graph.getPlaces());
                Collections.sort(places, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
                cachedPlaces = Collections.unmodifiableList(places);
            } catch (Exception e) {
                places = null;
            }
            final List<Node> result = places;
            MAIN.post(() -> {
                // Checked here on the main thread: the user may have left the screen while it loaded.
                if (!fragment.isAdded()) return;
                if (result == null) {
                    Toast.makeText(fragment.requireContext(),
                            "Could not load campus places", Toast.LENGTH_SHORT).show();
                } else {
                    showDialog(fragment, result, callback);
                }
            });
        });
    }

    private static void showDialog(Fragment fragment, List<Node> allPlaces, OnPicked callback) {
        Context context = fragment.requireContext();
        int pad = (int) (16 * context.getResources().getDisplayMetrics().density);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, 0);

        EditText search = new EditText(context);
        search.setHint("Search places");
        search.setSingleLine(true);
        root.addView(search, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ListView listView = new ListView(context);
        root.addView(listView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 'shown' = places matching the search; 'labels' = their names for the list
        List<Node> shown = new ArrayList<>(allPlaces);
        List<String> labels = new ArrayList<>();
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                context, android.R.layout.simple_list_item_1, labels);
        listView.setAdapter(adapter);

        Runnable refresh = () -> {
            String q = search.getText().toString().trim().toLowerCase();
            shown.clear();
            labels.clear();
            for (Node n : allPlaces) {
                if (q.isEmpty() || n.getName().toLowerCase().contains(q)) {
                    shown.add(n);
                    labels.add(n.getName());
                }
            }
            adapter.notifyDataSetChanged();
        };
        refresh.run();

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { refresh.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle("Pick a place")
                .setView(root)
                .setNegativeButton("Cancel", null)
                .create();

        listView.setOnItemClickListener((parent, view, position, id) -> {
            Node n = shown.get(position);
            callback.onPicked(new SavedLocation(n.getId(), n.getName(), n.getLat(), n.getLon()));
            dialog.dismiss();
        });

        dialog.show();
    }
}