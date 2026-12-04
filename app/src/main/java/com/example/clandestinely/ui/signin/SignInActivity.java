package com.example.clandestinely.ui.signin;

import android.content.Intent;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.clandestinely.ui.theme.TextSizeHelper;
import com.example.clandestinely.MainActivity;
import com.example.clandestinely.R;

/**
 * First screen of the app (FR6.1): "Sign in with Google" or "Continue as guest".
 * If the user is already signed in, it goes straight to MainActivity.
 */
public class SignInActivity extends ComponentActivity {

    /** M6: applies the text size setting (normal / large) to this screen. */
    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(TextSizeHelper.wrap(newBase));
    }

    private SignInViewModel viewModel;
    private Button googleButton;
    private Button guestButton;
    private ProgressBar progress;
    private TextView errorText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_sign_in);
        googleButton = findViewById(R.id.button_google);
        guestButton = findViewById(R.id.button_guest);
        progress = findViewById(R.id.progress);
        errorText = findViewById(R.id.text_error);

        viewModel = new ViewModelProvider(this).get(SignInViewModel.class);
        googleButton.setOnClickListener(v -> viewModel.signInWithGoogle(this));
        guestButton.setOnClickListener(v -> viewModel.signInAsGuest());

        viewModel.isLoading().observe(this, this::setLoading);
        viewModel.getError().observe(this, message -> {
            errorText.setText(message);
            errorText.setVisibility(message != null ? View.VISIBLE : View.GONE);
        });
        viewModel.isSignedIn().observe(this, signedIn -> {
            if (signedIn) openHome();
        });

        // Signed in from last time: skip this screen once the profile is checked.
        viewModel.resumeIfSignedIn();
    }

    private void setLoading(boolean loading) {
        googleButton.setEnabled(!loading);
        guestButton.setEnabled(!loading);
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void openHome() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
