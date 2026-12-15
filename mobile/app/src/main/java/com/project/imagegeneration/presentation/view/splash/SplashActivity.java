package com.project.imagegeneration.presentation.view.splash;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Lifecycle;

import com.project.imagegeneration.databinding.ActivitySplashBinding;
import com.project.imagegeneration.presentation.view.MainActivity;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.view.auth.AuthActivity;
import com.project.imagegeneration.presentation.view.onboarding.OnboardingActivity;
import com.project.imagegeneration.util.ServiceLocator;

/** The robot grows in, the name follows, then the right first screen opens. */
@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {

    private static final long DURATION_MS = 1300;

    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.goEdgeToEdge(this);
        ActivitySplashBinding binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.logo.setScaleX(0.6f);
        binding.logo.setScaleY(0.6f);
        binding.logo.setAlpha(0f);
        binding.logo.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(520)
                .setInterpolator(new OvershootInterpolator(1.6f)).start();

        binding.glow.setAlpha(0f);
        binding.glow.setScaleX(0.4f);
        binding.glow.setScaleY(0.4f);
        binding.glow.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(900)
                .setInterpolator(new DecelerateInterpolator()).start();

        binding.wordmark.setAlpha(0f);
        binding.wordmark.setTranslationY(24f);
        binding.wordmark.animate().alpha(1f).translationY(0f).setStartDelay(260).setDuration(420)
                .setInterpolator(new DecelerateInterpolator()).start();

        binding.tagline.setAlpha(0f);
        binding.tagline.animate().alpha(1f).setStartDelay(520).setDuration(400).start();
    }

    @Override
    protected void onStart() {
        super.onStart();
        handler.postDelayed(this::navigateNext, DURATION_MS);
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Leaving the app during the splash must not open a screen on top of another app
        handler.removeCallbacksAndMessages(null);
    }

    private void navigateNext() {
        if (isFinishing() || !getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.STARTED)) {
            return;
        }
        if (ServiceLocator.auth().getCurrentUser() != null) {
            startActivity(new Intent(this, MainActivity.class));
        } else if (ServiceLocator.preferences().isOnboardingComplete()) {
            AuthActivity.open(this, false);
        } else {
            startActivity(new Intent(this, OnboardingActivity.class));
        }
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }
}
