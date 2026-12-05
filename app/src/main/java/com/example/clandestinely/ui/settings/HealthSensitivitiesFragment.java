package com.example.clandestinely.ui.settings;

import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.clandestinely.R;
import com.example.clandestinely.data.model.Health;
import com.example.clandestinely.data.repository.UserRepository;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * M6 (FR6.2): health sensitivities. Saved on the phone (HealthPrefs) so the ticks show for guests
 * and offline, and to users/{uid}.health for signed-in users, which the tips read (FR3.2, e.g.
 * asthma means stronger haze advice). For signed-in users the profile is the source of truth.
 */
public class HealthSensitivitiesFragment extends Fragment {

    private final UserRepository users = new UserRepository();
    @Nullable private FirebaseUser signedInUser;   // null for guests
    private Health health;                         // what's on screen
    private CheckBox checkHeat, checkBreathing, checkUv;

    public HealthSensitivitiesFragment() {
        super(R.layout.fragment_health);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        signedInUser = user != null && !user.isAnonymous() ? user : null;
        health = HealthPrefs.load(requireContext());

        checkHeat = view.findViewById(R.id.checkHeat);
        checkBreathing = view.findViewById(R.id.checkBreathing);
        checkUv = view.findViewById(R.id.checkUv);
        showTicks();

        view.findViewById(R.id.rowHeat).setOnClickListener(v -> {
            health.setHeatSensitive(!health.getHeatSensitive());
            changed(Health.FIELD_HEAT_SENSITIVE, health.getHeatSensitive());
        });
        view.findViewById(R.id.rowBreathing).setOnClickListener(v -> {
            health.setAsthma(!health.getAsthma());
            changed(Health.FIELD_ASTHMA, health.getAsthma());
        });
        view.findViewById(R.id.rowUv).setOnClickListener(v -> {
            health.setUvSensitive(!health.getUvSensitive());
            changed(Health.FIELD_UV_SENSITIVE, health.getUvSensitive());
        });

        if (signedInUser != null) loadFromProfile(signedInUser.getUid());
    }

    private void showTicks() {
        checkHeat.setChecked(health.getHeatSensitive());
        checkBreathing.setChecked(health.getAsthma());
        checkUv.setChecked(health.getUvSensitive());
    }

    /** One tick changed: save on the phone and, if signed in, update just that flag. */
    private void changed(String field, boolean value) {
        showTicks();
        HealthPrefs.save(requireContext(), health);
        if (signedInUser != null) users.updateHealthFlag(signedInUser.getUid(), field, value);
    }

    /** Signed-in users: show what's on their profile (e.g. on a new phone), and keep a copy here. */
    private void loadFromProfile(String uid) {
        // Listener tied to the activity, so it's dropped if the screen closes first.
        users.getProfile(uid).addOnSuccessListener(requireActivity(), profile -> {
            if (profile == null || profile.getHealth() == null || !isAdded()) return;
            health = profile.getHealth();
            showTicks();
            HealthPrefs.save(requireContext(), health);
        });
    }
}
