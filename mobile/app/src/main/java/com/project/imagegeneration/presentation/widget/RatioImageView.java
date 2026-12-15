package com.project.imagegeneration.presentation.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;

import androidx.annotation.Nullable;

import com.google.android.material.imageview.ShapeableImageView;
import com.project.imagegeneration.R;

/** An image that takes its height from its width, so the grid keeps its shape before the picture arrives. */
public class RatioImageView extends ShapeableImageView {

    private float ratio = 1f;

    public RatioImageView(Context context) {
        this(context, null);
    }

    public RatioImageView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public RatioImageView(Context context, @Nullable AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        TypedArray values = context.obtainStyledAttributes(attrs, R.styleable.RatioImageView);
        ratio = values.getFloat(R.styleable.RatioImageView_ratio, 1f);
        values.recycle();
    }

    /** @param ratio width divided by height */
    public void setRatio(float ratio) {
        if (ratio > 0 && ratio != this.ratio) {
            this.ratio = ratio;
            requestLayout();
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        if (MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.UNSPECIFIED && width > 0) {
            int height = Math.round(width / ratio);
            super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
        } else {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        }
    }
}
