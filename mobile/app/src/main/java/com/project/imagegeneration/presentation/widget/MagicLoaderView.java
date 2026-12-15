package com.project.imagegeneration.presentation.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.project.imagegeneration.R;

/**
 * The canvas an image is "painted" on while the server makes it: a mosaic of brand coloured
 * tiles that light up in slow waves, as if the picture were being put together piece by piece.
 */
public class MagicLoaderView extends View {

    /** Tiles across the shorter side */
    private static final int TILES = 11;

    private final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tilePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sparklePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private final RectF tile = new RectF();
    private final Path clip = new Path();
    private final Path star = new Path();
    private final float cornerRadius;
    private final float gap;
    private final int brand;

    private float time;
    private long lastFrame;

    public MagicLoaderView(Context context) {
        this(context, null);
    }

    public MagicLoaderView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float density = getResources().getDisplayMetrics().density;
        cornerRadius = 24 * density;
        gap = 3 * density;
        brand = ContextCompat.getColor(context, R.color.brand);
        backgroundPaint.setColor(ContextCompat.getColor(context, R.color.surface_sunken));
        sparklePaint.setColor(ContextCompat.getColor(context, R.color.on_brand));
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        bounds.set(0, 0, w, h);
        clip.reset();
        clip.addRoundRect(bounds, cornerRadius, cornerRadius, Path.Direction.CW);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        long now = SystemClock.uptimeMillis();
        time += lastFrame == 0 ? 0 : Math.min(0.05f, (now - lastFrame) / 1000f);
        lastFrame = now;
        float w = getWidth();
        float h = getHeight();
        if (w == 0 || h == 0) {
            return;
        }

        canvas.save();
        canvas.clipPath(clip);
        canvas.drawRect(bounds, backgroundPaint);

        float size = (Math.min(w, h) - gap) / TILES;
        int columns = (int) Math.ceil(w / size);
        int rows = (int) Math.ceil(h / size);
        float left = (w - columns * size) / 2f;
        float top = (h - rows * size) / 2f;
        float round = size * 0.22f;
        // A bright band that sweeps across, corner to corner, every few seconds
        float sweep = (time * 0.28f) % 1.4f - 0.2f;

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                float x = column / (float) columns;
                float y = row / (float) rows;
                double waves = 0.5 + 0.25 * Math.sin(column * 0.9 + row * 0.55 - time * 2.1)
                        + 0.25 * Math.sin(column * 0.35 - row * 0.8 + time * 1.4);
                float band = 1f - Math.min(1f, Math.abs((x + y) / 2f - sweep) * 5f);
                float strength = (float) Math.max(0, Math.min(1, waves * 0.7 + band * 0.6));
                tilePaint.setColor(ColorUtils.setAlphaComponent(brand, (int) (18 + 200 * strength * strength)));
                float inset = gap / 2f + size * 0.08f * (1 - strength);
                tile.set(left + column * size + inset, top + row * size + inset,
                        left + (column + 1) * size - inset, top + (row + 1) * size - inset);
                canvas.drawRoundRect(tile, round, round, tilePaint);
            }
        }

        // A few sparkles that twinkle on top of the tiles
        float unit = size * 0.45f;
        for (int i = 0; i < 4; i++) {
            float twinkle = (float) (0.5 + 0.5 * Math.sin(time * 2.4 + i * 1.7));
            float sx = (0.2f + 0.6f * ((i * 0.37f + 0.13f) % 1f)) * w;
            float sy = (0.2f + 0.6f * ((i * 0.61f + 0.29f) % 1f)) * h;
            sparklePaint.setAlpha((int) (200 * twinkle));
            drawStar(canvas, sx, sy, unit * (0.6f + 0.5f * twinkle));
        }
        canvas.restore();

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
