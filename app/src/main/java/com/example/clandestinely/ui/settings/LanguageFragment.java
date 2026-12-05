package com.example.clandestinely.ui.settings;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.clandestinely.R;
import com.example.clandestinely.ui.theme.LanguageHelper;

/** M6 (FR6.3): app language, through LanguageHelper. */
public class LanguageFragment extends Fragment {

    private TextView tickEnglish;
    private TextView tickMalay;
    private String current;

    public LanguageFragment() {
        super(R.layout.fragment_language);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        current = LanguageHelper.get();

        tickEnglish = view.findViewById(R.id.tickEnglish);
        tickMalay = view.findViewById(R.id.tickMalay);
        showTick();

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());
        view.findViewById(R.id.rowEnglish).setOnClickListener(v ->
                askToChange("en", getString(R.string.language_english)));
        view.findViewById(R.id.rowMalay).setOnClickListener(v ->
                askToChange("ms", getString(R.string.language_malay)));
    }

    private void showTick() {
        tickEnglish.setVisibility(current.equals("en") ? View.VISIBLE : View.INVISIBLE);
        tickMalay.setVisibility(current.equals("ms") ? View.VISIBLE : View.INVISIBLE);
    }

    private void askToChange(String newCode, String newName) {
        if (newCode.equals(current)) return;
        String oldName = current.equals("en")
                ? getString(R.string.language_english)
                : getString(R.string.language_malay);

        new AlertDialog.Builder(requireContext())
                .setMessage(getString(R.string.language_change_confirm, oldName, newName))
                .setNegativeButton(R.string.dialog_no, null)
                .setPositiveButton(R.string.dialog_yes, (dialog, which) -> {
                    current = newCode;
                    showTick();
                    LanguageHelper.set(newCode);   // the screen reloads in the new language
                })
                .show();
    }
}