package com.project.imagegeneration.presentation.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.project.imagegeneration.R;

/**
 * A glowing orb that breathes while it waits and swells with the voice while it listens.
 * Feed it the loudness with {@link #setLevel(float)}.
 */
public class VoiceOrbView extends View {

    private static final int RINGS = 3;

    private final Paint corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix rotation = new Matrix();
    private final int start;
    private final int middle;
    private final int end;

    private LinearGradient coreShader;
    private float level;
    private float shownLevel;
    private float phase;
    private float spin;
    private boolean listening;
    private long lastFrame;

    public VoiceOrbView(Context context) {
        this(context, null);
    }

    public VoiceOrbView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        start = ContextCompat.getColor(context, R.color.gradient_start);
        middle = ContextCompat.getColor(context, R.color.gradient_middle);
        end = ContextCompat.getColor(context, R.color.gradient_end);
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(2 * getResources().getDisplayMetrics().density);
        ringPaint.setColor(middle);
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
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        float radius = Math.min(w, h) / 2f;
        float cx = w / 2f;
        float cy = h / 2f;
        coreShader = new LinearGradient(cx - radius, cy - radius, cx + radius, cy + radius,
                new int[]{start, middle, end}, null, Shader.TileMode.CLAMP);
        corePaint.setShader(coreShader);
        glowPaint.setShader(new RadialGradient(cx, cy, radius,
                new int[]{ColorUtils.setAlphaComponent(middle, 110), ColorUtils.setAlphaComponent(end, 40), 0},
                new float[]{0.2f, 0.6f, 1f}, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        long now = SystemClock.uptimeMillis();
        float seconds = lastFrame == 0 ? 0 : Math.min(0.05f, (now - lastFrame) / 1000f);
        lastFrame = now;
        shownLevel += (level - shownLevel) * 0.22f;
        phase = (phase + seconds * (listening ? 0.55f : 0.22f)) % 1f;
        spin = (spin + seconds * (listening ? 90 : 25)) % 360;

        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float maxRadius = Math.min(getWidth(), getHeight()) / 2f;
        float breathing = (float) Math.sin(phase * Math.PI * 2) * 0.03f;
        float coreRadius = maxRadius * (0.40f + breathing + shownLevel * 0.10f);

        glowPaint.setAlpha((int) (255 * (0.45f + 0.55f * shownLevel)));
        canvas.drawCircle(cx, cy, maxRadius * (0.78f + shownLevel * 0.22f), glowPaint);

        for (int i = 0; i < RINGS; i++) {
            float t = (phase + i / (float) RINGS) % 1f;
            float reach = listening ? 0.55f + 0.45f * shownLevel : 0.45f;
            float radius = coreRadius + (maxRadius - coreRadius) * t * reach;
            ringPaint.setAlpha((int) (255 * (1 - t) * (listening ? 0.55f : 0.25f)));
            canvas.drawCircle(cx, cy, radius, ringPaint);
        }

        if (coreShader != null) {
            rotation.setRotate(spin, cx, cy);
            coreShader.setLocalMatrix(rotation);
        }
        canvas.drawCircle(cx, cy, coreRadius, corePaint);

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
