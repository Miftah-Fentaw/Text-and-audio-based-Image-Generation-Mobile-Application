package com.project.imagegeneration.domain.model;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.project.imagegeneration.R;

/** The look of a generated image. */
public enum ImageStyle {
    ANY(R.string.style_any, R.drawable.ic_sparkle, null),
    PHOTO(R.string.style_photo, R.drawable.style_photo, "realistic photo"),
    ILLUSTRATION(R.string.style_illustration, R.drawable.style_illustration, "flat illustration"),
    THREE_D(R.string.style_3d, R.drawable.style_3d, "soft 3D render"),
    WATERCOLOR(R.string.style_watercolor, R.drawable.style_watercolor, "watercolor painting"),
    SKETCH(R.string.style_sketch, R.drawable.ic_edit, "pencil sketch"),
    COMIC(R.string.style_comic, R.drawable.style_comic, "comic book art"),
    PIXEL(R.string.style_pixel, R.drawable.style_pixel, "pixel art");

    @StringRes
    public final int label;
    @DrawableRes
    public final int icon;
    @Nullable
    private final String words;

    ImageStyle(@StringRes int label, @DrawableRes int icon, @Nullable String words) {
        this.label = label;
        this.icon = icon;
        this.words = words;
    }

    /** The prompt with the words that ask for this look. */
    public String applyTo(String prompt) {
        return words == null ? prompt.trim() : prompt.trim() + ", " + words;
    }
}
