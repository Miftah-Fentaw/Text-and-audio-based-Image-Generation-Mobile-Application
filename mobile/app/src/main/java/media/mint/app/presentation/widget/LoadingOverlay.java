package media.mint.app.presentation.widget;

import android.app.Activity;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentContainerView;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import media.mint.app.R;
import media.mint.app.presentation.view.Ui;

import java.util.ArrayList;
import java.util.List;

/**
 * The app's loading state: the Mint animation in the middle, with what is happening written under
 * it. What is behind is blurred (Android 12 and newer) and dimmed, and can't be touched.
 *
 * <p>Put one in a layout to cover its parent, or {@link #attach(Fragment)} one to cover a screen.
 * Children given to it in XML, such as a Cancel button, go under the text.
 */
public class LoadingOverlay extends FrameLayout {

    /** Loads quicker than this don't flash the overlay */
    private static final long SHOW_DELAY_MS = 150;
    private static final long FADE_MS = 200;
    /** After this the user is told that it's taking long, so it doesn't look stuck */
    private static final long SLOW_AFTER_MS = 8000;
    private static final float BLUR_DP = 16f;

    @Nullable
    private LinearLayout column;
    private LoadingAnimation animation;
    private TextView message;
    private TextView detail;
    /** The view this overlay covers and blurs, or null to cover its parent and blur what is under it */
    @Nullable
    private View target;
    private final List<View> blurred = new ArrayList<>();
    private boolean wanted;
    /** Whether the user asked for the coming load */
    private boolean asked;
    private final Runnable reveal = this::reveal;
    private final Runnable sayItsSlow = this::sayItsSlow;
    private boolean tellsWhenSlow = true;
    private boolean slowShown;
    private final OnLayoutChangeListener follow = (v, l, t, r, b, ol, ot, or, ob) -> cover();

    public LoadingOverlay(@NonNull Context context) {
        this(context, null);
    }

    public LoadingOverlay(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setClickable(true);
        setFocusable(true);
        setVisibility(GONE);
        setBackgroundColor(ContextCompat.getColor(context,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? R.color.loading_scrim : R.color.loading_scrim_solid));

        LinearLayout middle = (LinearLayout) LayoutInflater.from(context).inflate(R.layout.view_loading, this, false);
        animation = middle.findViewById(R.id.loading_animation);
        message = middle.findViewById(R.id.loading_message);
        detail = middle.findViewById(R.id.loading_detail);
        super.addView(middle, -1, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        column = middle;

        if (attrs != null) {
            TypedArray values = context.obtainStyledAttributes(attrs, R.styleable.LoadingOverlay);
            setText(message, values.getText(R.styleable.LoadingOverlay_loadingMessage));
            setText(detail, values.getText(R.styleable.LoadingOverlay_loadingDetail));
            values.recycle();
        }
    }

    /** Covers a screen with a new overlay, which goes away with the screen's views. */
    public static LoadingOverlay attach(Fragment fragment) {
        View screen = fragment.requireView();
        ViewGroup host;
        ViewParent parent = screen.getParent();
        if (fragment instanceof DialogFragment && parent instanceof FrameLayout
                && !(parent instanceof FragmentContainerView)) {
            // A sheet: inside its frame, so the overlay moves with it
            host = (ViewGroup) parent;
        } else {
            host = fragment.requireActivity().findViewById(android.R.id.content);
        }
        LoadingOverlay overlay = new LoadingOverlay(fragment.requireContext());
        overlay.cover(host, screen);
        fragment.getViewLifecycleOwner().getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onDestroy(@NonNull LifecycleOwner owner) {
                overlay.detach();
            }
        });
        return overlay;
    }

    /** Covers the whole of an activity's screen. */
    public static LoadingOverlay attach(Activity activity) {
        ViewGroup host = activity.findViewById(android.R.id.content);
        LoadingOverlay overlay = new LoadingOverlay(activity);
        overlay.cover(host, host.getChildAt(0));
        return overlay;
    }

    private void cover(ViewGroup host, View screen) {
        target = screen;
        host.addView(this, new LayoutParams(screen.getWidth(), screen.getHeight()));
        screen.addOnLayoutChangeListener(follow);
        cover();
    }

    /** Sits exactly over the target, wherever it is in the window. */
    private void cover() {
        if (target == null || !(getParent() instanceof View)) {
            return;
        }
        int[] hostAt = new int[2];
        int[] targetAt = new int[2];
        ((View) getParent()).getLocationInWindow(hostAt);
        target.getLocationInWindow(targetAt);
        setTranslationX(targetAt[0] - hostAt[0] - target.getTranslationX());
        setTranslationY(targetAt[1] - hostAt[1] - target.getTranslationY());
        ViewGroup.LayoutParams params = getLayoutParams();
        if (params.width != target.getWidth() || params.height != target.getHeight()) {
            params.width = target.getWidth();
            params.height = target.getHeight();
            setLayoutParams(params);
        }
    }

    private void detach() {
        removeCallbacks(reveal);
        removeCallbacks(sayItsSlow);
        unblur();
        if (target != null) {
            target.removeOnLayoutChangeListener(follow);
        }
        if (getParent() instanceof ViewGroup) {
            ((ViewGroup) getParent()).removeView(this);
        }
    }

    // Children from XML go under the text

    @Override
    public void addView(View child, int index, ViewGroup.LayoutParams params) {
        if (column == null) {
            super.addView(child, index, params);
            return;
        }
        LinearLayout.LayoutParams inColumn = params instanceof MarginLayoutParams
                ? new LinearLayout.LayoutParams((MarginLayoutParams) params)
                : new LinearLayout.LayoutParams(params);
        if (params instanceof LayoutParams && ((LayoutParams) params).gravity != LayoutParams.UNSPECIFIED_GRAVITY) {
            inColumn.gravity = ((LayoutParams) params).gravity;
        }
        column.addView(child, inColumn);
    }

    // Showing and hiding

    /** Shows with the text it already has, after a moment so a quick load doesn't flash. */
    public void show() {
        if (wanted) {
            return;
        }
        wanted = true;
        removeCallbacks(reveal);
        postDelayed(reveal, SHOW_DELAY_MS);
        watchForSlow();
    }

    /**
     * Whether to say so when loading takes long. Off while waiting for something other than the
     * connection, such as a choice in Google's sheet. Turning it on starts the wait again.
     */
    public void setTellsWhenSlow(boolean tells) {
        tellsWhenSlow = tells;
        if (wanted) {
            watchForSlow();
        }
    }

    private void watchForSlow() {
        removeCallbacks(sayItsSlow);
        if (tellsWhenSlow) {
            postDelayed(sayItsSlow, SLOW_AFTER_MS);
        }
    }

    private void sayItsSlow() {
        // Not over what the screen itself says there
        if (wanted && detail.getVisibility() != VISIBLE) {
            slowShown = true;
            setText(detail, getContext().getString(R.string.loading_slow));
        }
    }

    public void show(@StringRes int message) {
        show(getContext().getString(message), null);
    }

    /** Null text is left out. */
    public void show(@Nullable CharSequence message, @Nullable CharSequence detail) {
        setText(this.message, message);
        // Asked again for the same load, as when a state is observed twice: what was said stays
        if (!wanted || !slowShown || detail != null) {
            slowShown = false;
            setText(this.detail, detail);
        }
        show();
    }

    /** Shows at once, as when coming back to something that is already loading. */
    public void showNow() {
        wanted = true;
        removeCallbacks(reveal);
        if (getVisibility() != VISIBLE || getAlpha() < 1f) {
            reveal();
        }
    }

    public void setShowing(boolean showing, @StringRes int message) {
        if (showing) {
            show(message);
        } else {
            hide();
        }
    }

    /** The user asked for the next load, as by pulling to refresh, so it shows over what is there. */
    public void asked() {
        asked = true;
    }

    /**
     * For a list: shows while loading what the user asked for, or while there is nothing to show
     * yet. A quiet refresh of a list that is already there doesn't cover it.
     */
    public void setLoading(boolean loading, boolean nothingShown, @StringRes int message) {
        setLoading(loading, nothingShown, getContext().getString(message));
    }

    public void setLoading(boolean loading, boolean nothingShown, CharSequence message) {
        if (loading && (nothingShown || asked)) {
            show(message, null);
            return;
        }
        if (!loading) {
            asked = false;
        }
        hide();
    }

    public void setMessage(@Nullable CharSequence text) {
        setText(message, text);
    }

    public void setDetail(@Nullable CharSequence text) {
        setText(detail, text);
    }

    public boolean isShowing() {
        return wanted;
    }

    public void hide() {
        wanted = false;
        removeCallbacks(reveal);
        removeCallbacks(sayItsSlow);
        if (getVisibility() != VISIBLE) {
            return;
        }
        animate().cancel();
        if (Ui.animationsOff(getContext())) {
            finishHiding();
            return;
        }
        animate().alpha(0f).setDuration(FADE_MS).withEndAction(this::finishHiding).start();
    }

    private void reveal() {
        if (!wanted) {
            return;
        }
        cover();
        bringToFront();
        blur();
        animate().cancel();
        setVisibility(VISIBLE);
        animation.playAnimation();
        if (Ui.animationsOff(getContext())) {
            setAlpha(1f);
        } else {
            setAlpha(0f);
            animate().alpha(1f).setDuration(FADE_MS).start();
        }
        // Screen readers say what is loading when the overlay appears
        ViewCompat.setAccessibilityPaneTitle(this, message.getVisibility() == VISIBLE ? message.getText()
                : getContext().getString(R.string.loading));
    }

    private void finishHiding() {
        if (wanted) {
            return;
        }
        setVisibility(GONE);
        animation.pauseAnimation();
        unblur();
    }

    // The blur

    private void blur() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || !blurred.isEmpty()) {
            return;
        }
        if (target != null) {
            blurred.add(target);
        } else {
            ViewParent parent = getParent();
            if (parent instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) parent;
                for (int i = 0; i < group.getChildCount() && group.getChildAt(i) != this; i++) {
                    blurred.add(group.getChildAt(i));
                }
            }
        }
        float radius = Ui.dp(getContext(), BLUR_DP);
        RenderEffect effect = RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP);
        for (View view : blurred) {
            view.setRenderEffect(effect);
        }
    }

    private void unblur() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            for (View view : blurred) {
                view.setRenderEffect(null);
            }
        }
        blurred.clear();
    }

    private static void setText(TextView view, @Nullable CharSequence text) {
        boolean has = text != null && text.length() > 0;
        view.setText(has ? text : null);
        view.setVisibility(has ? VISIBLE : GONE);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        removeCallbacks(reveal);
        removeCallbacks(sayItsSlow);
        unblur();
    }
}
