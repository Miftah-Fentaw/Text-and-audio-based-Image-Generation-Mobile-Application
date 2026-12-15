package com.project.imagegeneration.presentation.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.project.imagegeneration.R;

import java.util.Random;

/** The canvas an image is "painted" on while the server makes it: flowing colours, a light sweep and sparkles. */
public class MagicLoaderView extends View {

    private static final int SPARKLES = 9;

    private final Paint colorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sweepPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sparklePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private final Matrix flow = new Matrix();
    private final Matrix sweep = new Matrix();
    private final Path star = new Path();
    private final float[][] sparkles = new float[SPARKLES][4];
    private final float cornerRadius;
    private final int[] colors;

    private LinearGradient colorShader;
    private LinearGradient sweepShader;
    private float time;
    private long lastFrame;

    public MagicLoaderView(Context context) {
        this(context, null);
    }

    public MagicLoaderView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        cornerRadius = 24 * getResources().getDisplayMetrics().density;
        colors = new int[]{
                ContextCompat.getColor(context, R.color.gradient_start),
                ContextCompat.getColor(context, R.color.gradient_middle),
                ContextCompat.getColor(context, R.color.gradient_end),
                Color.rgb(79, 70, 229)}; // indigo, so the colours stay clear as they blend
        dimPaint.setColor(Color.argb(80, 10, 8, 14));
        sparklePaint.setColor(Color.WHITE);
        Random random = new Random(7);
        for (float[] sparkle : sparkles) {
            sparkle[0] = 0.12f + random.nextFloat() * 0.76f; // x
            sparkle[1] = 0.12f + random.nextFloat() * 0.76f; // y
            sparkle[2] = 0.5f + random.nextFloat();          // size
            sparkle[3] = random.nextFloat() * 6.28f;         // phase
        }
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        bounds.set(0, 0, w, h);
        colorShader = new LinearGradient(0, 0, w, h,
                new int[]{colors[0], colors[1], colors[2], colors[1], colors[3], colors[0]},
                null, Shader.TileMode.MIRROR);
        colorPaint.setShader(colorShader);
        sweepShader = new LinearGradient(0, 0, w * 0.45f, 0,
                new int[]{Color.TRANSPARENT, Color.argb(70, 255, 255, 255), Color.TRANSPARENT},
                null, Shader.TileMode.CLAMP);
        sweepPaint.setShader(sweepShader);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        long now = SystemClock.uptimeMillis();
        time += lastFrame == 0 ? 0 : Math.min(0.05f, (now - lastFrame) / 1000f);
        lastFrame = now;
        float w = getWidth();
        float h = getHeight();
        if (colorShader == null || w == 0) {
            return;
        }

        float drift = (float) Math.sin(time * 0.6) * w * 0.6f + time * w * 0.25f;
        flow.setTranslate(drift, drift * h / w);
        flow.postRotate(time * 12, w / 2, h / 2);
        colorShader.setLocalMatrix(flow);
        canvas.drawRoundRect(bounds, cornerRadius, cornerRadius, colorPaint);
        canvas.drawRoundRect(bounds, cornerRadius, cornerRadius, dimPaint);

        float sweepX = ((time * 0.35f) % 1.6f - 0.4f) * w * 1.6f;
        sweep.setTranslate(sweepX, 0);
        sweep.postSkew(-0.3f, 0, sweepX, 0);
        sweepShader.setLocalMatrix(sweep);
        canvas.drawRoundRect(bounds, cornerRadius, cornerRadius, sweepPaint);

        float unit = Math.min(w, h) / 28f;
        for (float[] sparkle : sparkles) {
            float twinkle = (float) (0.5 + 0.5 * Math.sin(time * 2.2 + sparkle[3]));
            sparklePaint.setAlpha((int) (40 + 200 * twinkle));
            drawStar(canvas, sparkle[0] * w, sparkle[1] * h, unit * sparkle[2] * (0.6f + 0.6f * twinkle));
        }

        if (isShown()) {
            postInvalidateOnAnimation();
        }
    }

    /** A four pointed star, like the sparkle icon. */
    private void drawStar(Canvas canvas, float x, float y, float size) {
        float waist = size * 0.22f;
        star.reset();
        star.moveTo(x, y - size);
        star.quadTo(x + waist, y - waist, x + size, y);
        star.quadTo(x + waist, y + waist, x, y + size);
        star.quadTo(x - waist, y + waist, x - size, y);
        star.quadTo(x - waist, y - waist, x, y - size);
        star.close();
        canvas.drawPath(star, sparklePaint);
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
