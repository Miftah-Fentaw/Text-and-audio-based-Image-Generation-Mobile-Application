package com.project.imagegeneration.presentation.view.auth;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.project.imagegeneration.R;
import com.project.imagegeneration.presentation.view.MainActivity;
import com.project.imagegeneration.presentation.view.Ui;

/** Log in, sign up and password reset. */
public class AuthActivity extends AppCompatActivity {

    private static final String EXTRA_SIGN_UP = "sign_up";
    private static final String EXTRA_SESSION_ENDED = "session_ended";

    /** @param sessionEnded whether to tell the user that the server logged them out */
    public static void open(Context context, boolean sessionEnded) {
        context.startActivity(new Intent(context, AuthActivity.class)
                .putExtra(EXTRA_SESSION_ENDED, sessionEnded)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
    }

    public static void openSignUp(Context context) {
        context.startActivity(new Intent(context, AuthActivity.class).putExtra(EXTRA_SIGN_UP, true));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.goEdgeToEdge(this);
        setContentView(R.layout.activity_auth);
        Ui.padSystemBars(findViewById(R.id.auth_container));

        if (savedInstanceState == null) {
            Fragment first = getIntent().getBooleanExtra(EXTRA_SIGN_UP, false)
                    ? new SignUpFragment()
                    : SignInFragment.newInstance(getIntent().getBooleanExtra(EXTRA_SESSION_ENDED, false));
            getSupportFragmentManager().beginTransaction().replace(R.id.auth_container, first).commit();
        }
    }

    /** Switches between signing up and signing in. */
    void show(Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
                .setCustomAnimations(R.anim.tab_enter, R.anim.tab_exit)
                .replace(R.id.auth_container, fragment)
                .commit();
    }

    void showForgotPassword() {
        getSupportFragmentManager().beginTransaction()
                .setCustomAnimations(R.anim.screen_enter, R.anim.screen_exit,
                        R.anim.screen_pop_enter, R.anim.screen_pop_exit)
                .replace(R.id.auth_container, new ForgotPasswordFragment())
                .addToBackStack(null)
                .commit();
    }

    void openApp() {
        startActivity(new Intent(this, MainActivity.class));
        overridePendingTransition(R.anim.activity_enter, R.anim.activity_exit);
        finish();
    }
}
