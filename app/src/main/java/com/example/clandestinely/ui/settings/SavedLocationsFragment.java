package com.example.clandestinely.ui.settings;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.clandestinely.R;
import com.example.clandestinely.ui.PlacePicker;

import java.util.ArrayList;
import java.util.List;

public class SavedLocationsFragment extends Fragment {

    private LinearLayout listContainer;
    private TextView tvEmpty;
    private List<SavedLocation> locations = new ArrayList<>();

    public SavedLocationsFragment() {
        super(R.layout.fragment_saved_locations);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        listContainer = view.findViewById(R.id.listContainer);
        tvEmpty = view.findViewById(R.id.tvEmpty);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());

        view.findViewById(R.id.rowAdd).setOnClickListener(v ->
                PlacePicker.show(this, picked -> {
                    // Don't add the same place twice
                    for (SavedLocation existing : locations) {
                        boolean sameId = existing.id != null && existing.id.equals(picked.id);
                        boolean sameName = existing.name.equals(picked.name);
                        if (sameId || sameName) {
                            Toast.makeText(requireContext(),
                                    "Already saved", Toast.LENGTH_SHORT).show();
                            return;
                        }
                    }
                    locations.add(picked);
                    SavedLocationStore.save(requireContext(), locations);
                    render();
                })
        );
    }

    @Override
    public void onResume() {
        super.onResume();
        locations = SavedLocationStore.load(requireContext());
        render();
    }

    private void render() {
        listContainer.removeAllViews();
        tvEmpty.setVisibility(locations.isEmpty() ? View.VISIBLE : View.GONE);

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (SavedLocation loc : locations) {
            View row = inflater.inflate(R.layout.item_saved_location, listContainer, false);
            ((TextView) row.findViewById(R.id.tvLocationName)).setText(loc.name);

            // TEMPORARY: the edit screen comes in the next step.
            row.findViewById(R.id.btnEdit).setOnClickListener(v ->
                    Toast.makeText(requireContext(), "Edit screen coming soon?", Toast.LENGTH_SHORT).show());

            row.findViewById(R.id.btnDelete).setOnClickListener(v -> confirmDelete(loc));
            listContainer.addView(row);
        }
    }

    private void confirmDelete(SavedLocation loc) {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.saved_delete_title)
                .setMessage(getString(R.string.saved_delete_message, loc.name))
                .setNegativeButton(R.string.saved_delete_cancel, null)
                .setPositiveButton(R.string.saved_delete_confirm, (dialog, which) -> {
                    locations.remove(loc);
                    SavedLocationStore.save(requireContext(), locations);
                    render();
                })
                .show();
    }
}