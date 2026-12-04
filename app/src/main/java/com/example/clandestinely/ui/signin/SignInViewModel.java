package com.example.clandestinely.ui.signin;

import android.app.Activity;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.clandestinely.auth.AuthRepository;
import com.example.clandestinely.data.model.UserProfile;
import com.google.android.gms.tasks.Task;

/**
 * M6 sign-in screen (FR6.1). Keeps the running sign-in here instead of in the activity,
 * so the result still arrives if the screen is recreated (e.g. rotated) while Google's
 * sign-in screen is open.
 */
public class SignInViewModel extends ViewModel {

    private final AuthRepository authRepository = new AuthRepository();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> signedIn = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();

    public LiveData<Boolean> isLoading() {
        return loading;
    }

    /** Becomes true once sign-in worked and the screen should open Home. */
    public LiveData<Boolean> isSignedIn() {
        return signedIn;
    }

    /** Message to show after a failed sign-in, or null. */
    public LiveData<String> getError() {
        return error;
    }

    public void signInWithGoogle(@NonNull Activity activity) {
        if (busy()) return;
        run(authRepository.signInWithGoogle(activity));
    }

    public void signInAsGuest() {
        if (busy()) return;
        run(authRepository.signInAsGuest());
    }

    /** Signed in from last time: check the profile exists. If not, the user is signed out and stays here. */
    public void resumeIfSignedIn() {
        if (busy() || !authRepository.isSignedIn()) return;
        run(authRepository.resumeSession());
    }

    private boolean busy() {
        return Boolean.TRUE.equals(loading.getValue()) || Boolean.TRUE.equals(signedIn.getValue());
    }

    private void run(Task<UserProfile> signInTask) {
        loading.setValue(true);
        error.setValue(null);
        signInTask.addOnCompleteListener(task -> {
            loading.setValue(false);
            if (task.isSuccessful()) {
                signedIn.setValue(true);
            } else {
                error.setValue(AuthRepository.friendlyMessage(task.getException()));
            }
        });
    }
}
