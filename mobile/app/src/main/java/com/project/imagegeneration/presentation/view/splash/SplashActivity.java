package com.project.imagegeneration.presentation.view.splash;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.lifecycle.Lifecycle;
import androidx.vectordrawable.graphics.drawable.Animatable2Compat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.gif.GifDrawable;
import com.bumptech.glide.request.target.ImageViewTarget;
import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.ActivitySplashBinding;
import com.project.imagegeneration.presentation.view.MainActivity;
import com.project.imagegeneration.presentation.view.auth.AuthActivity;
import com.project.imagegeneration.presentation.view.onboarding.OnboardingActivity;
import com.project.imagegeneration.util.ServiceLocator;

// A custom splash is needed because the system one cannot play the animated lettering
@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {

    /** The animation takes 2 seconds. This only matters if it cannot be played. */
    private static final long MAX_DURATION_MS = 4000;

    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(true);
        ActivitySplashBinding binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        Glide.with(this).asGif().load(R.drawable.mediahub_splash).into(new ImageViewTarget<GifDrawable>(binding.ivSplashGif) {
            @Override
            protected void setResource(@Nullable GifDrawable animation) {
                view.setImageDrawable(animation);
                if (animation != null) {
                    animation.setLoopCount(1);
                    animation.registerAnimationCallback(new Animatable2Compat.AnimationCallback() {
                        @Override
                        public void onAnimationEnd(Drawable drawable) {
                            navigateNext();
                        }
                    });
                }
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        handler.postDelayed(this::navigateNext, MAX_DURATION_MS);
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
        Class<?> next;
        if (ServiceLocator.auth().getCurrentUser() != null) {
            next = MainActivity.class;
        } else if (ServiceLocator.preferences().isOnboardingComplete()) {
            next = AuthActivity.class;
        } else {
            next = OnboardingActivity.class;
        }
        startActivity(new Intent(this, next));
        finish();
    }
}
