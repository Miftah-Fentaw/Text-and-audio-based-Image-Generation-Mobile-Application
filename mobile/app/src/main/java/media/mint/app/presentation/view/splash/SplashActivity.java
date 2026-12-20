package media.mint.app.presentation.view.splash;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Lifecycle;
import androidx.vectordrawable.graphics.drawable.Animatable2Compat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.load.resource.gif.GifDrawable;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import media.mint.app.R;
import media.mint.app.databinding.ActivitySplashBinding;
import media.mint.app.presentation.view.MainActivity;
import media.mint.app.presentation.view.Ui;
import media.mint.app.presentation.view.auth.AuthActivity;
import media.mint.app.presentation.view.onboarding.OnboardingActivity;
import media.mint.app.util.ServiceLocator;

/** The Mint animation plays once on lime, the finished logo stays a moment, then the right first screen opens. */
@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {

    /** How long the finished logo stays before moving on */
    private static final long HOLD_MS = 450;
    /** With animations turned off, how long the still logo shows */
    private static final long STILL_MS = 700;
    /** Moves on even if the animation never reports its end */
    private static final long LONGEST_MS = 3200;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean animationDone;
    private boolean started;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Lime in both themes, so the bar icons are always dark
        Ui.goEdgeToEdge(this, true);
        ActivitySplashBinding binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (Ui.animationsOff(this)) {
            binding.animation.setVisibility(View.GONE);
            binding.still.setVisibility(View.VISIBLE);
            animationDone = true;
            return;
        }
        Glide.with(this)
                .asGif()
                .load(R.raw.mint_splash)
                .listener(new RequestListener<GifDrawable>() {
                    @Override
                    public boolean onLoadFailed(@Nullable GlideException e, @Nullable Object model,
                                                @NonNull Target<GifDrawable> target, boolean isFirstResource) {
                        binding.still.setVisibility(View.VISIBLE);
                        onAnimationDone();
                        return false;
                    }

                    @Override
                    public boolean onResourceReady(@NonNull GifDrawable resource, @NonNull Object model,
                                                   Target<GifDrawable> target, @NonNull DataSource dataSource,
                                                   boolean isFirstResource) {
                        // The file loops forever and holds its last frame for seconds; here it plays once
                        resource.setLoopCount(1);
                        resource.registerAnimationCallback(new Animatable2Compat.AnimationCallback() {
                            @Override
                            public void onAnimationEnd(Drawable drawable) {
                                onAnimationDone();
                            }
                        });
                        return false;
                    }
                })
                .into(binding.animation);
    }

    @Override
    protected void onStart() {
        super.onStart();
        started = true;
        handler.postDelayed(this::navigateNext, animationDone ? holdTime() : LONGEST_MS);
    }

    @Override
    protected void onStop() {
        super.onStop();
        started = false;
        // Leaving the app during the splash must not open a screen on top of another app
        handler.removeCallbacksAndMessages(null);
    }

    private void onAnimationDone() {
        if (animationDone) {
            return;
        }
        animationDone = true;
        if (started) {
            handler.removeCallbacksAndMessages(null);
            handler.postDelayed(this::navigateNext, holdTime());
        }
    }

    private long holdTime() {
        return Ui.animationsOff(this) ? STILL_MS : HOLD_MS;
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
