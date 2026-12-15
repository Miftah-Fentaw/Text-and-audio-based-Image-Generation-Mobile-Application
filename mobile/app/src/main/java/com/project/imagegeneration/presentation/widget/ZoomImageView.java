package com.project.imagegeneration.presentation.widget;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatImageView;

/** An image that can be pinched, dragged and double tapped to zoom. */
public class ZoomImageView extends AppCompatImageView {

    private static final float MAX_ZOOM = 5f;
    private static final float DOUBLE_TAP_ZOOM = 2.5f;

    private final Matrix fit = new Matrix();
    private final Matrix zoom = new Matrix();
    private final Matrix shown = new Matrix();
    private final RectF imageBounds = new RectF();
    private final float[] values = new float[9];
    private final ScaleGestureDetector scaleDetector;
    private final GestureDetector gestureDetector;

    @Nullable
    private Runnable onTap;
    private ValueAnimator animator;

    public ZoomImageView(Context context) {
        this(context, null);
    }

    public ZoomImageView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setScaleType(ScaleType.MATRIX);
        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(@NonNull ScaleGestureDetector detector) {
                float factor = detector.getScaleFactor();
                float target = Math.max(1f, Math.min(MAX_ZOOM, currentZoom() * factor));
                factor = target / currentZoom();
                zoom.postScale(factor, factor, detector.getFocusX(), detector.getFocusY());
                apply();
                return true;
            }
        });
        gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onScroll(@Nullable MotionEvent e1, @NonNull MotionEvent e2, float dx, float dy) {
                if (currentZoom() > 1.01f) {
                    zoom.postTranslate(-dx, -dy);
                    apply();
                }
                return true;
            }

            @Override
            public boolean onDoubleTap(@NonNull MotionEvent e) {
                animateZoom(currentZoom() > 1.01f ? 1f : DOUBLE_TAP_ZOOM, e.getX(), e.getY());
                return true;
            }

            @Override
            public boolean onSingleTapConfirmed(@NonNull MotionEvent e) {
                if (onTap != null) {
                    onTap.run();
                }
                return true;
            }
        });
    }

    /** Called on a single tap, for example to show or hide the controls. */
    public void setOnTapListener(@Nullable Runnable onTap) {
        this.onTap = onTap;
    }

    public void resetZoom() {
        zoom.reset();
        apply();
    }

    @Override
    public void setImageDrawable(@Nullable Drawable drawable) {
        super.setImageDrawable(drawable);
        fitImage();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        fitImage();
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        scaleDetector.onTouchEvent(event);
        gestureDetector.onTouchEvent(event);
        // A zoomed image keeps the gesture to itself, so a pager or a sheet around it does not move
        getParent().requestDisallowInterceptTouchEvent(currentZoom() > 1.01f || event.getPointerCount() > 1);
        return true;
    }

    private void fitImage() {
        Drawable drawable = getDrawable();
        if (drawable == null || getWidth() == 0 || drawable.getIntrinsicWidth() <= 0) {
            return;
        }
        RectF source = new RectF(0, 0, drawable.getIntrinsicWidth(), drawable.getIntrinsicHeight());
        RectF target = new RectF(0, 0, getWidth(), getHeight());
        fit.setRectToRect(source, target, Matrix.ScaleToFit.CENTER);
        zoom.reset();
        apply();
    }

    private float currentZoom() {
        zoom.getValues(values);
        return values[Matrix.MSCALE_X];
    }

    /** Shows fit and zoom together, keeping the image on screen without empty space at its edges. */
    private void apply() {
        Drawable drawable = getDrawable();
        if (drawable == null) {
            return;
        }
        shown.set(fit);
        shown.postConcat(zoom);
        imageBounds.set(0, 0, drawable.getIntrinsicWidth(), drawable.getIntrinsicHeight());
        shown.mapRect(imageBounds);
        float dx = correction(imageBounds.left, imageBounds.right, getWidth());
        float dy = correction(imageBounds.top, imageBounds.bottom, getHeight());
        if (dx != 0 || dy != 0) {
            zoom.postTranslate(dx, dy);
            shown.postTranslate(dx, dy);
        }
        setImageMatrix(shown);
    }

    private static float correction(float start, float end, float size) {
        float length = end - start;
        if (length <= size) {
            return (size - length) / 2f - start;
        }
        if (start > 0) {
            return -start;
        }
        if (end < size) {
            return size - end;
        }
        return 0;
    }

    private void animateZoom(float target, float focusX, float focusY) {
        if (animator != null) {
            animator.cancel();
        }
        animator = ValueAnimator.ofFloat(currentZoom(), target);
        animator.setDuration(240);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(animation -> {
            float factor = (float) animation.getAnimatedValue() / currentZoom();
            zoom.postScale(factor, factor, focusX, focusY);
            apply();
        });
        animator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator != null) {
            animator.cancel();
        }
    }
}
