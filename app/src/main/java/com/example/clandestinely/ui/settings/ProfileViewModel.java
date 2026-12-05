package com.example.clandestinely.ui.settings;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.clandestinely.auth.AuthRepository;

/** M6 Profile screen: signing out. */
public class ProfileViewModel extends ViewModel {

    private final AuthRepository auth = new AuthRepository();
    private final MutableLiveData<Boolean> signingOut = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> signedOut = new MutableLiveData<>(false);

    /** True while sign-out is running. */
    public LiveData<Boolean> getSigningOut() {
        return signingOut;
    }

    /** True once sign-out has finished, so the screen can go to the sign-in page. */
    public LiveData<Boolean> getSignedOut() {
        return signedOut;
    }

    /**
     * Signs out. AuthRepository removes this phone's push token first, so the next person on
     * the phone doesn't get this user's alerts. Offline, it waits until it can reach Firestore.
     */
    public void signOut(@NonNull Context appContext) {
        if (Boolean.TRUE.equals(signingOut.getValue())) return;
        signingOut.setValue(true);
        auth.signOut(appContext).addOnCompleteListener(task -> {
            clearUserData(appContext);
            signedOut.setValue(true);
        });
    }

    /**
     * Forgets this user's health ticks and saved places on the phone, so the next person to sign in
     * doesn't see them (or upload them to their own profile). Language, text size and theme stay,
     * since those are phone settings.
     */
    private static void clearUserData(Context context) {
        HealthPrefs.clear(context);
        SavedLocationStore.clear(context);
    }
}
