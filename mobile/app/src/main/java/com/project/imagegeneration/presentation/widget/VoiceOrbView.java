package com.project.imagegeneration.presentation.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.project.imagegeneration.R;

/**
 * A brand coloured orb that breathes while it waits. While it listens its edge ripples
 * with the voice and rings flow out of it. Feed it the loudness with {@link #setLevel(float)}.
 */
public class VoiceOrbView extends View {

    private static final int RINGS = 3;
    private static final int EDGE_POINTS = 72;

    private final Paint corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint haloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path edge = new Path();
    private final int brand;

    private float level;
    private float shownLevel;
    private float phase;
    private float wave;
    private boolean listening;
    private long lastFrame;

    public VoiceOrbView(Context context) {
        this(context, null);
    }

    public VoiceOrbView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        brand = ContextCompat.getColor(context, R.color.brand);
        corePaint.setColor(brand);
        haloPaint.setColor(brand);
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(2 * getResources().getDisplayMetrics().density);
        ringPaint.setColor(brand);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /** @param level loudness from 0 to 1 */
    public void setLevel(float level) {
        this.level = Math.max(0f, Math.min(1f, level));
    }

    /** Listening rings move faster and stronger than the waiting ones. */
    public void setListening(boolean listening) {
        this.listening = listening;
        if (!listening) {
            level = 0;
        }
        invalidate();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        long now = SystemClock.uptimeMillis();
        float seconds = lastFrame == 0 ? 0 : Math.min(0.05f, (now - lastFrame) / 1000f);
        lastFrame = now;
        shownLevel += (level - shownLevel) * 0.2f;
        phase = (phase + seconds * (listening ? 0.55f : 0.22f)) % 1f;
        wave += seconds * (listening ? 4.5f : 1.2f);

        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float maxRadius = Math.min(getWidth(), getHeight()) / 2f;
        float breathing = (float) Math.sin(phase * Math.PI * 2) * 0.03f;
        float coreRadius = maxRadius * (0.42f + breathing + shownLevel * 0.08f);

        // A soft disc behind everything that grows with the voice
        haloPaint.setColor(ColorUtils.setAlphaComponent(brand, (int) (255 * (0.10f + 0.12f * shownLevel))));
        canvas.drawCircle(cx, cy, maxRadius * (0.74f + shownLevel * 0.24f), haloPaint);

        for (int i = 0; i < RINGS; i++) {
            float t = (phase + i / (float) RINGS) % 1f;
            float reach = listening ? 0.55f + 0.45f * shownLevel : 0.45f;
            float radius = coreRadius + (maxRadius - coreRadius) * t * reach;
            ringPaint.setAlpha((int) (255 * (1 - t) * (listening ? 0.6f : 0.3f)));
            canvas.drawCircle(cx, cy, radius, ringPaint);
        }

        // The orb itself: a circle whose edge ripples with the voice
        float ripple = coreRadius * (0.015f + shownLevel * 0.09f);
        edge.rewind();
        for (int i = 0; i <= EDGE_POINTS; i++) {
            double angle = i * Math.PI * 2 / EDGE_POINTS;
            double r = coreRadius
                    + ripple * Math.sin(angle * 3 + wave)
                    + ripple * 0.6 * Math.sin(angle * 5 - wave * 1.3)
                    + ripple * 0.4 * Math.sin(angle * 7 + wave * 0.7);
            float x = cx + (float) (Math.cos(angle) * r);
            float y = cy + (float) (Math.sin(angle) * r);
            if (i == 0) {
                edge.moveTo(x, y);
            } else {
                edge.lineTo(x, y);
            }
        }
        edge.close();
        canvas.drawPath(edge, corePaint);

        if (isShown()) {
            postInvalidateOnAnimation();
        }
    }

    @Override
    public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        if (isVisible) {
            lastFrame = 0;
            invalidate();
        }
    }
}
