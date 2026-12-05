package com.example.clandestinely.ui.settings;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.clandestinely.data.model.AlertPrefs;
import com.example.clandestinely.data.model.UserProfile;
import com.example.clandestinely.data.repository.UserRepository;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * M6 Weather alerts screen: loads the user's alert preferences and saves changes (FR2.3).
 * AlertCheckWorker and AlertMessagingService read the same users/{uid}.alertPrefs,
 * so a change here applies to the next alert.
 */
public class SettingsViewModel extends ViewModel {

    private final UserRepository users = new UserRepository();
    private final MutableLiveData<UserProfile> profile = new MutableLiveData<>();
    private final MutableLiveData<Boolean> saveFailed = new MutableLiveData<>(false);

    public SettingsViewModel() {
        load();
    }

    /** The signed-in user's profile. Guests (or no profile yet) get a guest profile with defaults. */
    public LiveData<UserProfile> getProfile() {
        return profile;
    }

    /** True after a save fails. Call {@link #onSaveErrorShown()} once the message is shown. */
    public LiveData<Boolean> getSaveFailed() {
        return saveFailed;
    }

    public void onSaveErrorShown() {
        saveFailed.setValue(false);
    }

    /** Saves new alert preferences. Does nothing for guests (saveSettings skips them anyway). */
    public void saveAlertPrefs(@NonNull AlertPrefs prefs) {
        UserProfile current = profile.getValue();
        if (current == null || current.isGuest()) return;

        current.setAlertPrefs(prefs);
        users.saveSettings(current, current.getSettings(), prefs)
                .addOnFailureListener(e -> saveFailed.setValue(true));
    }

    private void load() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || user.isAnonymous()) {
            profile.setValue(guestProfile());
            return;
        }
        users.getProfile(user.getUid())
                .addOnSuccessListener(p -> profile.setValue(p != null ? p : guestProfile()))
                .addOnFailureListener(e -> profile.setValue(guestProfile()));
    }

    /** Default settings, locked, for guests or when the profile can't be loaded. */
    private static UserProfile guestProfile() {
        UserProfile p = new UserProfile();
        p.setGuest(true);
        return p;
    }
}
