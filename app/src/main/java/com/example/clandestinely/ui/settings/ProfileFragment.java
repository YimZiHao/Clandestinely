package com.example.clandestinely.ui.settings;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.clandestinely.R;
import com.example.clandestinely.ui.signin.SignInActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class ProfileFragment extends Fragment {

    public ProfileFragment() {
        super(R.layout.fragment_profile);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        TextView tvInitial = view.findViewById(R.id.tvAvatarInitial);
        TextView tvName = view.findViewById(R.id.tvName);
        TextView tvEmail = view.findViewById(R.id.tvEmail);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        boolean isGuest = user == null || user.isAnonymous();

        if (isGuest) {
            tvInitial.setText("G");
            tvName.setText(R.string.profile_guest);
            tvEmail.setText(R.string.profile_guest_hint);
        } else {
            String name = user.getDisplayName();
            String email = user.getEmail();
            if (name == null || name.trim().isEmpty()) {
                // No Google name: uses part of the email before the @
                name = (email != null && email.contains("@"))
                        ? email.substring(0, email.indexOf('@'))
                        : getString(R.string.profile_guest);
            }
            name = name.trim();
            // Name can still be empty (e.g. blank Google name and an odd email), so don't crash on it.
            tvInitial.setText(name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase());
            tvName.setText(name);
            if (email != null) {
                tvEmail.setText(email);
            } else {
                tvEmail.setVisibility(View.GONE);
            }
        }
        view.findViewById(R.id.rowAlerts).setOnClickListener(v -> open(SettingsFragment.newInstance()));
        view.findViewById(R.id.rowSavedLocations).setOnClickListener(v -> open(new SavedLocationsFragment()));
        view.findViewById(R.id.rowLanguage).setOnClickListener(v -> open(new LanguageFragment()));
        view.findViewById(R.id.rowHealth).setOnClickListener(v -> open(new HealthSensitivitiesFragment()));
        view.findViewById(R.id.rowAccessibility).setOnClickListener(v -> open(new AccessibilityFragment()));

        setUpSignOut(view, isGuest);
    }

    /** Sign out: confirm first (guests lose their account for good), then go to the sign-in screen. */
    private void setUpSignOut(View view, boolean isGuest) {
        ProfileViewModel viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);
        TextView signOut = view.findViewById(R.id.btnSignOut);

        signOut.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_sign_out_title)
                .setMessage(isGuest ? R.string.settings_sign_out_guest_message
                        : R.string.settings_sign_out_message)
                .setNegativeButton(R.string.dialog_no, null)
                .setPositiveButton(R.string.profile_sign_out,
                        (dialog, which) -> viewModel.signOut(requireContext().getApplicationContext()))
                .show());

        viewModel.getSigningOut().observe(getViewLifecycleOwner(), running -> {
            boolean busy = Boolean.TRUE.equals(running);
            signOut.setEnabled(!busy);
            signOut.setText(busy ? R.string.settings_signing_out : R.string.profile_sign_out);
        });

        viewModel.getSignedOut().observe(getViewLifecycleOwner(), done -> {
            if (!Boolean.TRUE.equals(done)) return;
            // Clear the back stack so Back can't return to the signed-in screens.
            Intent intent = new Intent(requireContext(), SignInActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
    }

    private void open(Fragment fragment) {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
    }
}