package com.example.clandestinely.ui.settings;

import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.clandestinely.R;
import com.example.clandestinely.ui.theme.TextSizeHelper;
import com.example.clandestinely.ui.theme.ThemeHelper;

/**
 * M6 (FR6.3): text size and theme. Text size goes through TextSizeHelper (applied in every
 * activity) and theme through ThemeHelper (applied at app start), so both stick after a restart.
 */
public class AccessibilityFragment extends Fragment {

    public AccessibilityFragment() {
        super(R.layout.fragment_accessibility);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());

        // ---- Text size ----
        LinearLayout sizeBox = view.findViewById(R.id.sizeContainer);
        String[] sizeNames = {getString(R.string.size_normal), getString(R.string.size_large)};
        String[] sizeCodes = {TextSizeHelper.NORMAL, TextSizeHelper.LARGE};
        int[] previewDp = {16, 22};   // dp, so each option shows its own size
        String currentSize = TextSizeHelper.get(requireContext());

        for (int i = 0; i < sizeNames.length; i++) {
            final String code = sizeCodes[i];
            View row = addRow(sizeBox, sizeNames[i], previewDp[i], code.equals(currentSize));
            row.setOnClickListener(v -> {
                if (code.equals(currentSize)) return;
                TextSizeHelper.set(requireContext(), code);
                requireActivity().recreate();   // reload the screen with the new size
            });
        }

        // ---- Theme ----
        LinearLayout themeBox = view.findViewById(R.id.themeContainer);
        String[] themeNames = {getString(R.string.theme_dark), getString(R.string.theme_light)};
        boolean[] themeLight = {false, true};
        boolean currentLight = ThemeHelper.isLight(requireContext());

        for (int i = 0; i < themeNames.length; i++) {
            final boolean light = themeLight[i];
            View row = addRow(themeBox, themeNames[i], 0, light == currentLight);
            row.setOnClickListener(v -> {
                if (light == currentLight) return;
                ThemeHelper.setLight(requireContext(), light);   // saves and switches right away
            });
        }
    }

    // Adds one tick-row to a container. sizeDp of 0 means "use the default size".
    private View addRow(LinearLayout parent, String label, int sizeDp, boolean selected) {
        View row = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_option_row, parent, false);
        TextView text = row.findViewById(R.id.tvOption);
        text.setText(label);
        if (sizeDp > 0) text.setTextSize(TypedValue.COMPLEX_UNIT_DIP, sizeDp);
        row.findViewById(R.id.tvTick).setVisibility(selected ? View.VISIBLE : View.INVISIBLE);
        parent.addView(row);
        return row;
    }
}