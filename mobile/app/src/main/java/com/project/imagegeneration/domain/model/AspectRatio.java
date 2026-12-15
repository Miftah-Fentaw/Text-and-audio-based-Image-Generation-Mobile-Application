package com.project.imagegeneration.domain.model;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.project.imagegeneration.R;

/** The shape of a generated image. {@link #value} is what the server receives. */
public enum AspectRatio {
    SQUARE("1:1", 1f, R.string.ratio_square, R.drawable.ratio_1_1),
    PORTRAIT("3:4", 3f / 4f, R.string.ratio_portrait, R.drawable.ratio_3_4),
    LANDSCAPE("4:3", 4f / 3f, R.string.ratio_landscape, R.drawable.ratio_4_3),
    STORY("9:16", 9f / 16f, R.string.ratio_story, R.drawable.ratio_9_16),
    WIDE("16:9", 16f / 9f, R.string.ratio_wide, R.drawable.ratio_16_9);

    public final String value;
    /** Width divided by height */
    public final float ratio;
    @StringRes
    public final int label;
    @DrawableRes
    public final int icon;

    AspectRatio(String value, float ratio, @StringRes int label, @DrawableRes int icon) {
        this.value = value;
        this.ratio = ratio;
        this.label = label;
        this.icon = icon;
    }

    /** The ratio with this value, or square when it is unknown. */
    public static AspectRatio from(@Nullable String value) {
        for (AspectRatio ratio : values()) {
            if (ratio.value.equals(value) || ratio.name().equals(value)) {
                return ratio;
            }
        }
        return SQUARE;
    }
}
