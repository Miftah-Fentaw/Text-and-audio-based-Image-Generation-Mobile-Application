package com.project.imagegeneration.presentation.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.project.imagegeneration.R;

/** Page dots where the current one stretches into a pill, following the finger while pages are swiped. */
public class PageDotsView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF dot = new RectF();
    private final float size;
    private final float wide;
    private final float gap;
    private final int selectedColor;
    private final int otherColor;

    private int count = 3;
    private float position;

    public PageDotsView(Context context) {
        this(context, null);
    }

    public PageDotsView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float density = getResources().getDisplayMetrics().density;
        size = 8 * density;
        wide = 26 * density;
        gap = 8 * density;
        selectedColor = ContextCompat.getColor(context, R.color.accent);
        otherColor = ContextCompat.getColor(context, R.color.outline_strong);
    }

    public void setCount(int count) {
        this.count = count;
        requestLayout();
    }

    /** @param position the page, with the fraction of the swipe towards the next one */
    public void setPosition(float position) {
        this.position = position;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = (int) (wide + (count - 1) * (size + gap)) + getPaddingLeft() + getPaddingRight();
        int height = (int) size + getPaddingTop() + getPaddingBottom();
        setMeasuredDimension(resolveSize(width, widthMeasureSpec), resolveSize(height, heightMeasureSpec));
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        float x = getPaddingLeft();
        float top = (getHeight() - size) / 2f;
        for (int i = 0; i < count; i++) {
            float selected = Math.max(0f, 1f - Math.abs(i - position));
            float width = size + (wide - size) * selected;
            paint.setColor(ColorUtils.blendARGB(otherColor, selectedColor, selected));
            dot.set(x, top, x + width, top + size);
            canvas.drawRoundRect(dot, size / 2, size / 2, paint);
            x += width + gap;
        }
    }
}
