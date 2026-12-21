package media.mint.app.presentation.widget;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Build;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.NestedScrollingChild3;
import androidx.core.view.NestedScrollingChildHelper;
import androidx.core.view.NestedScrollingParent3;
import androidx.core.view.NestedScrollingParentHelper;
import androidx.core.view.ViewCompat;

import media.mint.app.R;

/**
 * Pull to refresh with the Mint loading animation. Pulling a list down at its top brings the
 * animation down in a round badge, turning with the pull; letting go past the line calls the
 * listener, which shows the screen's {@link LoadingOverlay}. Holds one list, or a frame with a list
 * and its empty view, like the layout it replaces.
 */
public class PullRefreshLayout extends FrameLayout implements NestedScrollingParent3, NestedScrollingChild3 {

    public interface OnRefreshListener {
        void onRefresh();
    }

    /** The badge moves half as far as the finger, then slows down past the line. */
    private static final float DRAG_RATE = 0.5f;
    private static final int INVALID_POINTER = -1;

    private final NestedScrollingParentHelper parentHelper = new NestedScrollingParentHelper(this);
    private final NestedScrollingChildHelper childHelper = new NestedScrollingChildHelper(this);
    private final int[] parentConsumed = new int[2];
    private final int[] parentOffset = new int[2];
    private final int[] scratch = new int[2];
    private final int touchSlop;
    /** How far the badge travels before letting go refreshes. */
    private final float trigger;
    private final float maxPull;
    private final float badgeSize;
    private final float rest;
    private final View badge;
    private final LoadingAnimation animation;

    @Nullable private View scrolling;
    @Nullable private OnRefreshListener listener;
    @Nullable private ValueAnimator settling;
    /** How far the finger has pulled past the top of the list. */
    private float pulledRaw;
    private boolean armed;
    private boolean nestedScrolling;
    private boolean dragging;
    private float downY;
    private float lastY;
    private int pointerId = INVALID_POINTER;

    public PullRefreshLayout(@NonNull Context context) {
        this(context, null);
    }

    public PullRefreshLayout(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float dp = getResources().getDisplayMetrics().density;
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        trigger = 88 * dp;
        maxPull = 132 * dp;
        badgeSize = 48 * dp;
        rest = 12 * dp;
        setNestedScrollingEnabled(true);

        FrameLayout round = new FrameLayout(context);
        round.setBackgroundResource(R.drawable.bg_loading_badge);
        round.setElevation(4 * dp);
        animation = new LoadingAnimation(context);
        animation.pauseAnimation();
        animation.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        int inner = Math.round(40 * dp);
        round.addView(animation, new LayoutParams(inner, inner, Gravity.CENTER));
        round.setVisibility(GONE);
        badge = round;
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        // After the list from the layout, so the badge is drawn over it
        addView(badge, new LayoutParams(Math.round(badgeSize), Math.round(badgeSize),
                Gravity.TOP | Gravity.CENTER_HORIZONTAL));
    }

    public void setOnRefreshListener(@Nullable OnRefreshListener listener) {
        this.listener = listener;
    }

    /**
     * The list whose top decides whether pulling refreshes. Needed when the list sits in a frame
     * with its empty view; without it the first view inside is used.
     */
    public void setScrollingView(@Nullable View scrolling) {
        this.scrolling = scrolling;
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (!enabled && pulledRaw > 0) {
            letGo(false);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (settling != null) {
            settling.cancel();
        }
        super.onDetachedFromWindow();
    }

    // ---------- The badge ----------

    private boolean canPull() {
        return isEnabled() && listener != null && settling == null;
    }

    private boolean listCanScrollUp() {
        View list = scrolling;
        if (list == null || list.getVisibility() != VISIBLE) {
            list = getChildCount() > 0 && getChildAt(0) != badge ? getChildAt(0) : null;
        }
        return list != null && list.canScrollVertically(-1);
    }

    /** Badge travel for a pull: the finger's distance, slowed, easing off past the line. */
    private float travelFor(float raw) {
        float travel = raw * DRAG_RATE;
        if (travel <= trigger) {
            return travel;
        }
        float extra = maxPull - trigger;
        return trigger + extra * (1f - (float) Math.exp(-(travel - trigger) / extra));
    }

    private void pullTo(float raw) {
        pulledRaw = Math.max(0f, raw);
        float travel = travelFor(pulledRaw);
        showBadge(travel);
        boolean nowArmed = travel >= trigger;
        if (nowArmed != armed) {
            armed = nowArmed;
            if (armed) {
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                animation.resumeAnimation();
            } else {
                animation.pauseAnimation();
            }
        }
        if (!armed) {
            // The diamonds turn with the pull, one turn by the line
            animation.setProgress(Math.min(1f, travel / trigger) * 0.999f);
        }
    }

    private void showBadge(float travel) {
        if (travel <= 0f) {
            badge.setVisibility(GONE);
            return;
        }
        float progress = Math.min(1f, travel / trigger);
        badge.setVisibility(VISIBLE);
        badge.setTranslationY(travel + rest - badgeSize - rest * (1f - progress));
        badge.setAlpha(Math.min(1f, progress * 1.6f));
        float scale = 0.55f + 0.45f * progress;
        badge.setScaleX(scale);
        badge.setScaleY(scale);
    }

    /** The finger is off the screen: refresh if past the line, and send the badge back up. */
    private void letGo(boolean mayRefresh) {
        boolean refresh = mayRefresh && travelFor(pulledRaw) >= trigger && listener != null;
        float from = travelFor(pulledRaw);
        pulledRaw = 0f;
        armed = false;
        if (refresh) {
            performHapticFeedback(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                    ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.VIRTUAL_KEY);
            listener.onRefresh();
        }
        if (from <= 0f) {
            badge.setVisibility(GONE);
            animation.pauseAnimation();
            return;
        }
        if (!refresh) {
            animation.pauseAnimation();
        }
        ValueAnimator back = ValueAnimator.ofFloat(from, 0f);
        back.setDuration(refresh ? 320 : 220);
        back.setInterpolator(new PathInterpolator(0.4f, 0f, 0.2f, 1f));
        back.addUpdateListener(a -> showBadge((float) a.getAnimatedValue()));
        back.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator a) {
                settling = null;
                badge.setVisibility(GONE);
                animation.pauseAnimation();
            }
        });
        settling = back;
        back.start();
    }

    // ---------- Pulling a view that doesn't scroll by itself, like an empty view ----------

    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        if (!canPull() || nestedScrolling || listCanScrollUp()) {
            return false;
        }
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pointerId = event.getPointerId(0);
                downY = event.getY();
                dragging = false;
                break;
            case MotionEvent.ACTION_MOVE:
                startDragIfPulled(event);
                break;
            case MotionEvent.ACTION_POINTER_UP:
                pointerUp(event);
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                pointerId = INVALID_POINTER;
                break;
            default:
                break;
        }
        return dragging;
    }

    // A pull is not a tap, so there is no click to perform
    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!canPull() || nestedScrolling) {
            return false;
        }
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pointerId = event.getPointerId(0);
                downY = event.getY();
                dragging = false;
                return !listCanScrollUp();
            case MotionEvent.ACTION_MOVE: {
                startDragIfPulled(event);
                int index = event.findPointerIndex(pointerId);
                if (dragging && index >= 0) {
                    float y = event.getY(index);
                    pullTo(pulledRaw + y - lastY);
                    lastY = y;
                }
                return true;
            }
            case MotionEvent.ACTION_POINTER_DOWN: {
                int index = event.getActionIndex();
                pointerId = event.getPointerId(index);
                lastY = event.getY(index);
                return true;
            }
            case MotionEvent.ACTION_POINTER_UP:
                pointerUp(event);
                return true;
            case MotionEvent.ACTION_UP:
                if (dragging) {
                    letGo(true);
                }
                dragging = false;
                pointerId = INVALID_POINTER;
                return false;
            case MotionEvent.ACTION_CANCEL:
                if (dragging) {
                    letGo(false);
                }
                dragging = false;
                pointerId = INVALID_POINTER;
                return false;
            default:
                return true;
        }
    }

    private void startDragIfPulled(MotionEvent event) {
        int index = event.findPointerIndex(pointerId);
        if (dragging || index < 0) {
            return;
        }
        float y = event.getY(index);
        if (y - downY > touchSlop) {
            dragging = true;
            lastY = downY + touchSlop;
        }
    }

    private void pointerUp(MotionEvent event) {
        int index = event.getActionIndex();
        if (event.getPointerId(index) == pointerId) {
            int other = index == 0 ? 1 : 0;
            pointerId = event.getPointerId(other);
            lastY = event.getY(other);
        }
    }

    @Override
    public void requestDisallowInterceptTouchEvent(boolean disallow) {
        // A list that scrolls itself tells us through nested scrolling; others may not stop the pull
        View list = scrolling != null ? scrolling : (getChildCount() > 0 ? getChildAt(0) : null);
        if (list != null && !ViewCompat.isNestedScrollingEnabled(list)) {
            return;
        }
        super.requestDisallowInterceptTouchEvent(disallow);
    }

    // ---------- Pulling a list: nested scrolling from the list, passed on to our own parents ----------

    @Override
    public boolean onStartNestedScroll(@NonNull View child, @NonNull View target, int axes, int type) {
        return isEnabled() && (axes & ViewCompat.SCROLL_AXIS_VERTICAL) != 0;
    }

    @Override
    public void onNestedScrollAccepted(@NonNull View child, @NonNull View target, int axes, int type) {
        parentHelper.onNestedScrollAccepted(child, target, axes, type);
        startNestedScroll(axes & ViewCompat.SCROLL_AXIS_VERTICAL, type);
        if (type == ViewCompat.TYPE_TOUCH) {
            nestedScrolling = true;
            pulledRaw = 0f;
        }
    }

    @Override
    public void onNestedPreScroll(@NonNull View target, int dx, int dy, @NonNull int[] consumed, int type) {
        // Pushing back up first takes the badge back, then scrolls the list
        if (type == ViewCompat.TYPE_TOUCH && dy > 0 && pulledRaw > 0) {
            int take = (int) Math.min(dy, Math.ceil(pulledRaw));
            consumed[1] = take;
            pullTo(pulledRaw - take);
        }
        parentConsumed[0] = 0;
        parentConsumed[1] = 0;
        if (dispatchNestedPreScroll(dx - consumed[0], dy - consumed[1], parentConsumed, null, type)) {
            consumed[0] += parentConsumed[0];
            consumed[1] += parentConsumed[1];
        }
    }

    @Override
    public void onNestedScroll(@NonNull View target, int dxConsumed, int dyConsumed, int dxUnconsumed,
                               int dyUnconsumed, int type, @NonNull int[] consumed) {
        int before = consumed[1];
        dispatchNestedScroll(dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed, parentOffset, type, consumed);
        int left = dyUnconsumed - (consumed[1] - before);
        if (left < 0 && type == ViewCompat.TYPE_TOUCH && canPull() && !target.canScrollVertically(-1)) {
            consumed[1] += left;
            pullTo(pulledRaw - left);
        }
    }

    @Override
    public void onNestedScroll(@NonNull View target, int dxConsumed, int dyConsumed, int dxUnconsumed,
                               int dyUnconsumed, int type) {
        scratch[0] = 0;
        scratch[1] = 0;
        onNestedScroll(target, dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed, type, scratch);
    }

    @Override
    public void onStopNestedScroll(@NonNull View target, int type) {
        parentHelper.onStopNestedScroll(target, type);
        if (type == ViewCompat.TYPE_TOUCH) {
            nestedScrolling = false;
            if (pulledRaw > 0) {
                letGo(true);
            }
        }
        stopNestedScroll(type);
    }

    @Override
    public boolean onNestedPreFling(@NonNull View target, float velocityX, float velocityY) {
        // A list let go while pulled doesn't fling
        return pulledRaw > 0 || dispatchNestedPreFling(velocityX, velocityY);
    }

    @Override
    public boolean onNestedFling(@NonNull View target, float velocityX, float velocityY, boolean consumed) {
        return dispatchNestedFling(velocityX, velocityY, consumed);
    }

    @Override
    public int getNestedScrollAxes() {
        return parentHelper.getNestedScrollAxes();
    }

    // The older parent calls, from views that only know them

    @Override
    public boolean onStartNestedScroll(@NonNull View child, @NonNull View target, int axes) {
        return onStartNestedScroll(child, target, axes, ViewCompat.TYPE_TOUCH);
    }

    @Override
    public void onNestedScrollAccepted(@NonNull View child, @NonNull View target, int axes) {
        onNestedScrollAccepted(child, target, axes, ViewCompat.TYPE_TOUCH);
    }

    @Override
    public void onNestedPreScroll(@NonNull View target, int dx, int dy, @NonNull int[] consumed) {
        onNestedPreScroll(target, dx, dy, consumed, ViewCompat.TYPE_TOUCH);
    }

    @Override
    public void onNestedScroll(@NonNull View target, int dxConsumed, int dyConsumed, int dxUnconsumed,
                               int dyUnconsumed) {
        onNestedScroll(target, dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed, ViewCompat.TYPE_TOUCH);
    }

    @Override
    public void onStopNestedScroll(@NonNull View target) {
        onStopNestedScroll(target, ViewCompat.TYPE_TOUCH);
    }

    // As a nested scrolling child of our own parents

    @Override
    public void setNestedScrollingEnabled(boolean enabled) {
        childHelper.setNestedScrollingEnabled(enabled);
    }

    @Override
    public boolean isNestedScrollingEnabled() {
        return childHelper.isNestedScrollingEnabled();
    }

    @Override
    public boolean startNestedScroll(int axes, int type) {
        return childHelper.startNestedScroll(axes, type);
    }

    @Override
    public boolean startNestedScroll(int axes) {
        return childHelper.startNestedScroll(axes);
    }

    @Override
    public void stopNestedScroll(int type) {
        childHelper.stopNestedScroll(type);
    }

    @Override
    public void stopNestedScroll() {
        childHelper.stopNestedScroll();
    }

    @Override
    public boolean hasNestedScrollingParent(int type) {
        return childHelper.hasNestedScrollingParent(type);
    }

    @Override
    public boolean hasNestedScrollingParent() {
        return childHelper.hasNestedScrollingParent();
    }

    @Override
    public void dispatchNestedScroll(int dxConsumed, int dyConsumed, int dxUnconsumed, int dyUnconsumed,
                                     @Nullable int[] offsetInWindow, int type, @NonNull int[] consumed) {
        childHelper.dispatchNestedScroll(dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed, offsetInWindow,
                type, consumed);
    }

    @Override
    public boolean dispatchNestedScroll(int dxConsumed, int dyConsumed, int dxUnconsumed, int dyUnconsumed,
                                        @Nullable int[] offsetInWindow, int type) {
        return childHelper.dispatchNestedScroll(dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed,
                offsetInWindow, type);
    }

    @Override
    public boolean dispatchNestedScroll(int dxConsumed, int dyConsumed, int dxUnconsumed, int dyUnconsumed,
                                        @Nullable int[] offsetInWindow) {
        return childHelper.dispatchNestedScroll(dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed,
                offsetInWindow);
    }

    @Override
    public boolean dispatchNestedPreScroll(int dx, int dy, @Nullable int[] consumed,
                                           @Nullable int[] offsetInWindow, int type) {
        return childHelper.dispatchNestedPreScroll(dx, dy, consumed, offsetInWindow, type);
    }

    @Override
    public boolean dispatchNestedPreScroll(int dx, int dy, @Nullable int[] consumed,
                                           @Nullable int[] offsetInWindow) {
        return childHelper.dispatchNestedPreScroll(dx, dy, consumed, offsetInWindow);
    }

    @Override
    public boolean dispatchNestedFling(float velocityX, float velocityY, boolean consumed) {
        return childHelper.dispatchNestedFling(velocityX, velocityY, consumed);
    }

    @Override
    public boolean dispatchNestedPreFling(float velocityX, float velocityY) {
        return childHelper.dispatchNestedPreFling(velocityX, velocityY);
    }
}
