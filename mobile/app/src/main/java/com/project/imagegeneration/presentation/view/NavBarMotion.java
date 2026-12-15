package com.project.imagegeneration.presentation.view;

import android.animation.Animator;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import androidx.annotation.Nullable;

import com.project.imagegeneration.databinding.ActivityMainBinding;
import com.project.imagegeneration.presentation.view.Navigator.Tab;

import java.util.Map;

/**
 * Moves the bottom bar between tabs: a pill slides behind the open tab, stretching as it goes,
 * and the icon it lands on gives a small bounce. The create button gets a ring instead.
 */
final class NavBarMotion {

    private static final long SLIDE_MS = 420;

    private final ActivityMainBinding binding;
    private final Map<Tab, View> items;
    private final Map<Tab, View> icons;
    @Nullable
    private Tab shown;
    @Nullable
    private Animator running;

    NavBarMotion(ActivityMainBinding binding, Map<Tab, View> items, Map<Tab, View> icons) {
        this.binding = binding;
        this.items = items;
        this.icons = icons;
    }

    void moveTo(Tab tab, boolean animate) {
        View indicator = binding.navIndicator;
        boolean create = tab == Tab.CREATE;
        View ring = binding.createRing;
        ring.animate().alpha(create ? 1f : 0f).scaleX(create ? 1f : 0.8f).scaleY(create ? 1f : 0.8f)
                .setDuration(animate ? 220 : 0).start();

        View item = items.get(tab);
        if (create || item == null || item.getWidth() == 0) {
            indicator.animate().alpha(create ? 0f : indicator.getAlpha()).scaleY(create ? 0.6f : 1f)
                    .setDuration(animate ? 180 : 0).start();
            if (animate && create && tab != shown) {
                bounce(icons.get(tab));
            }
            shown = tab;
            return;
        }

        // The item sits in a full width frame in the same padded parent as the indicator
        View slot = item.getParent() instanceof ViewGroup && item.getParent() != binding.navItems
                ? (View) item.getParent() : item;
        int width = Math.round(slot.getWidth() * 0.86f);
        ViewGroup.LayoutParams params = indicator.getLayoutParams();
        if (params.width != width) {
            params.width = width;
            indicator.setLayoutParams(params);
        }
        float target = slot.getLeft() + (slot.getWidth() - width) / 2f;

        if (running != null) {
            running.cancel();
        }
        boolean wasHidden = indicator.getAlpha() < 0.5f;
        if (!animate || wasHidden) {
            indicator.setTranslationX(target);
            indicator.setScaleX(1f);
            if (animate) {
                indicator.setScaleY(0.6f);
                indicator.animate().alpha(1f).scaleY(1f).setDuration(220)
                        .setInterpolator(new OvershootInterpolator(2f)).start();
            } else {
                indicator.setAlpha(1f);
                indicator.setScaleY(1f);
            }
        } else {
            ObjectAnimator slide = ObjectAnimator.ofFloat(indicator, View.TRANSLATION_X, target);
            slide.setInterpolator(new OvershootInterpolator(1.1f));
            // Stretches in the middle of the move, like something soft being pulled
            ObjectAnimator stretch = ObjectAnimator.ofFloat(indicator, View.SCALE_X, 1f, 1.35f, 1f);
            stretch.setInterpolator(new DecelerateInterpolator());
            AnimatorSet set = new AnimatorSet();
            set.playTogether(slide, stretch);
            set.setDuration(SLIDE_MS);
            set.start();
            running = set;
        }
        if (animate && tab != shown) {
            bounce(icons.get(tab));
        }
        shown = tab;
    }

    private void bounce(@Nullable View icon) {
        if (icon == null) {
            return;
        }
        icon.setScaleX(0.72f);
        icon.setScaleY(0.72f);
        icon.animate().scaleX(1f).scaleY(1f).setDuration(380)
                .setInterpolator(new OvershootInterpolator(3f)).start();
    }
}
