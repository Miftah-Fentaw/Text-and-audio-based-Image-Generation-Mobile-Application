package com.project.imagegeneration.presentation.view;

import android.graphics.Color;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.view.OneShotPreDrawListener;
import androidx.fragment.app.Fragment;

import com.google.android.material.transition.Hold;
import com.google.android.material.transition.MaterialContainerTransform;
import com.google.android.material.transition.MaterialFadeThrough;
import com.google.android.material.transition.MaterialSharedAxis;
import com.project.imagegeneration.R;

/**
 * How screens move, following Material motion:
 * tabs fade through each other, screens opened on top slide in from the side,
 * and an image grows out of its card into its own screen.
 */
public final class Motion {

    private static final long CONTAINER_MS = 380;

    private Motion() {
    }

    /** Between tabs, which are not related to each other. */
    public static void tab(Fragment incoming, @Nullable Fragment outgoing) {
        incoming.setEnterTransition(new MaterialFadeThrough());
        if (outgoing != null) {
            outgoing.setExitTransition(new MaterialFadeThrough());
        }
    }

    /** A screen opened on top of another goes forward, and back again when it closes. */
    public static void push(Fragment incoming, @Nullable Fragment outgoing) {
        incoming.setEnterTransition(new MaterialSharedAxis(MaterialSharedAxis.X, true));
        incoming.setReturnTransition(new MaterialSharedAxis(MaterialSharedAxis.X, false));
        if (outgoing != null) {
            outgoing.setExitTransition(new MaterialSharedAxis(MaterialSharedAxis.X, true));
            outgoing.setReenterTransition(new MaterialSharedAxis(MaterialSharedAxis.X, false));
        }
    }

    /** The card a screen was opened from grows into it. The page behind stays until it is covered. */
    public static void grow(Fragment incoming, @Nullable Fragment outgoing) {
        MaterialContainerTransform transform = new MaterialContainerTransform();
        transform.setDrawingViewId(R.id.nav_host_fragment);
        transform.setScrimColor(Color.TRANSPARENT);
        transform.setDuration(CONTAINER_MS);
        transform.setFadeMode(MaterialContainerTransform.FADE_MODE_THROUGH);
        incoming.setSharedElementEnterTransition(transform);
        incoming.setEnterTransition(new MaterialFadeThrough());
        incoming.setReturnTransition(new MaterialFadeThrough());
        if (outgoing != null) {
            Hold hold = new Hold();
            hold.setDuration(CONTAINER_MS);
            outgoing.setExitTransition(hold);
            outgoing.setReenterTransition(null);
        }
    }

    /** The name that pairs a card with the screen it opens. */
    public static String nameFor(String creationId) {
        return "creation_" + creationId;
    }

    /**
     * Waits for a list to be drawn before a screen comes back, so the card an image shrinks
     * back into is there.
     */
    public static void waitForList(Fragment fragment, View list) {
        fragment.postponeEnterTransition();
        OneShotPreDrawListener.add(list, fragment::startPostponedEnterTransition);
    }
}
