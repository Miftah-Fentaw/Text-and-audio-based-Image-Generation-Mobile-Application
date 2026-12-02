package com.project.imagegeneration.presentation.view.splash;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.project.imagegeneration.R;
import com.project.imagegeneration.presentation.view.MainActivity;
import com.project.imagegeneration.presentation.view.auth.AuthActivity;
import com.project.imagegeneration.presentation.view.onboarding.OnboardingActivity;

public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DURATION_MS = 2000; // 2 seconds

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        ImageView ivSplashGif = findViewById(R.id.iv_splash_gif);

        // Load splash GIF using Glide
        Glide.with(this)
                .asGif()
                .load(R.drawable.mediahub_splash)
                .into(ivSplashGif);

        // Delay for 2 seconds then route to appropriate screen
        new Handler(Looper.getMainLooper()).postDelayed(this::navigateNext, SPLASH_DURATION_MS);
    }

    private void navigateNext() {
        boolean isOnboardingComplete = getSharedPreferences("app_prefs", MODE_PRIVATE)
                .getBoolean("onboarding_complete", false);

        boolean isUserLoggedIn = getSharedPreferences("app_prefs", MODE_PRIVATE)
                .getBoolean("user_logged_in", false);

        Intent intent;
        if (!isOnboardingComplete) {
            intent = new Intent(this, OnboardingActivity.class);
        } else if (!isUserLoggedIn) {
            intent = new Intent(this, AuthActivity.class);
        } else {
            intent = new Intent(this, MainActivity.class);
        }

        startActivity(intent);
        finish();
    }
}
