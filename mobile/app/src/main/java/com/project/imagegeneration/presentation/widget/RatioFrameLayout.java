package com.project.imagegeneration.presentation.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.widget.FrameLayout;

import androidx.annotation.Nullable;

import com.project.imagegeneration.R;

/**
 * A frame with a fixed shape. It fills the width when it can, and otherwise shrinks so it fits the
 * height it is given, which keeps a tall image on screen in landscape.
 */
public class RatioFrameLayout extends FrameLayout {

    private float ratio = 1f;

    public RatioFrameLayout(Context context) {
        this(context, null);
    }

    public RatioFrameLayout(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        TypedArray values = context.obtainStyledAttributes(attrs, R.styleable.RatioFrameLayout);
        ratio = values.getFloat(R.styleable.RatioFrameLayout_frameRatio, 1f);
        values.recycle();
    }

    /** @param ratio width divided by height */
    public void setRatio(float ratio) {
        if (ratio > 0 && ratio != this.ratio) {
            this.ratio = ratio;
            requestLayout();
        }
    }

    public float getRatio() {
        return ratio;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = Math.round(width / ratio);
        int maxHeight = MeasureSpec.getSize(heightMeasureSpec);
        if (MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.UNSPECIFIED && height > maxHeight && maxHeight > 0) {
            height = maxHeight;
            width = Math.round(height * ratio);
        }
        super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
    }
}
