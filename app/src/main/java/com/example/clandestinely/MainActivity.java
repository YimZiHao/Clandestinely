package com.example.clandestinely;

import android.content.Context;
import android.os.Bundle;
import android.util.Log;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.example.clandestinely.ui.theme.TextSizeHelper;
import com.example.clandestinely.ui.ask.AskFragment;
import com.example.clandestinely.ui.report.ReportHazardFragment;
import com.example.clandestinely.alerts.AlertCheckWorker;
import com.example.clandestinely.data.repository.UserRepository;
import com.example.clandestinely.ui.forecast.ForecastFragment;
import com.example.clandestinely.ui.home.HomeFragment;
import com.example.clandestinely.ui.route.RouteFragment;
import com.example.clandestinely.ui.settings.ProfileFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.messaging.FirebaseMessaging;

public class MainActivity extends AppCompatActivity {

    /** M6: applies the text size setting (normal / large) to this screen. */
    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(TextSizeHelper.wrap(newBase));
    }


    private static final String TAG = "MainActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.bottom_nav), (v, insets) -> insets);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // M2: start the background weather alert check (only runs once; KEEP).
        AlertCheckWorker.schedule(this);
        // M2: register this phone for push alerts.
        saveFcmToken();

        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, new HomeFragment())
                    .commit();
            bottomNav.getMenu().setGroupCheckable(0, true, false);   // allow unchecking
            for (int i = 0; i < bottomNav.getMenu().size(); i++) {
                bottomNav.getMenu().getItem(i).setChecked(false);    // no tab selected
            }
            bottomNav.getMenu().setGroupCheckable(0, true, true);    // back to one-at-a-time
        }
        bottomNav.setOnItemReselectedListener(item -> {
            if (item.getItemId() == R.id.nav_forecast) {
                bottomNav.getMenu().setGroupCheckable(0, true, true);
                item.setChecked(true);
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, new ForecastFragment())
                        .commit();
            }
        });
        bottomNav.setOnItemSelectedListener(item -> {
            bottomNav.getMenu().setGroupCheckable(0, true, true);
            int id = item.getItemId();
            getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
            Fragment fragment;
            if (id == R.id.nav_forecast) {
                fragment = new ForecastFragment();
            } else if (id == R.id.nav_route) {
                fragment = new RouteFragment();   // M4 Route screen
            } else if (id == R.id.nav_ai_chat) {
                fragment = new AskFragment();       // M3b Ask CuacaUM
            } else if (id == R.id.nav_report) {
                fragment = ReportHazardFragment.newInstance();
            } else {
                fragment = new ProfileFragment();   // M6 Profile
            }
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .commit();
            return true;
        });

        // Back: from any tab, return to Home. On Home, Back closes the app as normal.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
                    getSupportFragmentManager().popBackStack();
                    return;
                }
                Fragment current = getSupportFragmentManager()
                        .findFragmentById(R.id.fragment_container);
                if (current instanceof HomeFragment) {
                    setEnabled(false);                          // let the system handle it
                    getOnBackPressedDispatcher().onBackPressed();
                    setEnabled(true);
                    return;
                }
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, new HomeFragment())
                        .commit();
                // Reset the highlight to the start state without firing the tab listener,
                // so tapping Forecast from Home still opens it (via the reselect listener).
                bottomNav.getMenu().findItem(R.id.nav_forecast).setChecked(true);
                bottomNav.getMenu().setGroupCheckable(0, true, false);   // allow unchecking
                for (int i = 0; i < bottomNav.getMenu().size(); i++) {
                    bottomNav.getMenu().getItem(i).setChecked(false);    // no tab selected
                }
                bottomNav.getMenu().setGroupCheckable(0, true, true);    // back to one-at-a-time
            }
        });
    }

    /** M2: make sure this phone's push token is saved under the signed-in user. */
    private void saveFcmToken() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        FirebaseMessaging.getInstance().getToken()
                .addOnSuccessListener(token -> {
                    Log.d(TAG, "FCM token: " + token);       // copy this for send-test-alert.js
                    new UserRepository().addFcmToken(user.getUid(), token)
                            .addOnFailureListener(e -> Log.w(TAG, "Couldn't save FCM token.", e));
                })
                .addOnFailureListener(e -> Log.w(TAG, "Couldn't get FCM token.", e));
    }
}