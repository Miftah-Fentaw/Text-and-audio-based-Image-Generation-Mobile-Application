package com.project.imagegeneration.presentation.view.auth;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.fragment.app.Fragment;

import com.project.imagegeneration.R;
import com.project.imagegeneration.presentation.view.MainActivity;
import com.project.imagegeneration.presentation.view.Ui;

public class AuthActivity extends AppCompatActivity {

    private static final String EXTRA_SIGN_UP = "sign_up";

    public static Intent signUpIntent(Context context) {
        return new Intent(context, AuthActivity.class).putExtra(EXTRA_SIGN_UP, true);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_auth);
        Ui.stayAboveKeyboard(findViewById(R.id.auth_container));

        if (savedInstanceState == null) {
            show(getIntent().getBooleanExtra(EXTRA_SIGN_UP, false) ? new SignUpFragment() : new SignInFragment());
        }
    }

    /** Switches between signing up and signing in. */
    void show(Fragment fragment) {
        getSupportFragmentManager().beginTransaction().replace(R.id.auth_container, fragment).commit();
    }

    void showForgotPassword() {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.auth_container, new ForgotPasswordFragment())
                .addToBackStack(null)
                .commit();
    }

    void openApp() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
