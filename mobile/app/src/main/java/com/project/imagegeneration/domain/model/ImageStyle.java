package com.project.imagegeneration.domain.model;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.project.imagegeneration.R;

import java.util.Locale;

/** The look of a generated image. {@link #id} is what the server receives. */
public enum ImageStyle {
    ANY("auto", R.string.style_any, R.string.style_desc_any, R.drawable.idea_skycity, null),
    PHOTO("photo", R.string.style_photo, R.string.style_desc_photo, R.drawable.idea_lighthouse, "realistic photo"),
    ILLUSTRATION("illustration", R.string.style_illustration, R.string.style_desc_illustration, R.drawable.idea_fox, "flat illustration"),
    THREE_D("3d", R.string.style_3d, R.string.style_desc_3d, R.drawable.idea_treehouse, "soft 3D render"),
    WATERCOLOR("watercolor", R.string.style_watercolor, R.string.style_desc_watercolor, R.drawable.idea_whale, "watercolor painting"),
    SKETCH("sketch", R.string.style_sketch, R.string.style_desc_sketch, R.drawable.idea_balloons, "pencil sketch"),
    COMIC("comic", R.string.style_comic, R.string.style_desc_comic, R.drawable.idea_neon, "comic book art"),
    PIXEL("pixel_art", R.string.style_pixel, R.string.style_desc_pixel, R.drawable.idea_planet, "pixel art");

    public final String id;
    @StringRes
    public final int label;
    /** One line about the look */
    @StringRes
    public final int description;
    /** A drawing that shows the look. It is not a generated image. */
    @DrawableRes
    public final int preview;
    @Nullable
    private final String words;

    ImageStyle(String id, @StringRes int label, @StringRes int description, @DrawableRes int preview,
               @Nullable String words) {
        this.id = id;
        this.label = label;
        this.description = description;
        this.preview = preview;
        this.words = words;
    }

    /** The prompt with the words that ask for this look. */
    public String applyTo(String prompt) {
        return words == null ? prompt.trim() : prompt.trim() + ", " + words;
    }

    /** The prompt without the words this style added to it, so it can be written again. */
    public String removeFrom(String prompt) {
        String trimmed = prompt.trim();
        if (words != null && trimmed.toLowerCase(Locale.ROOT).endsWith(", " + words.toLowerCase(Locale.ROOT))) {
            return trimmed.substring(0, trimmed.length() - words.length() - 2).trim();
        }
        return trimmed;
    }

    /** Whether the picture should be shown without colours, like a pencil drawing. */
    public boolean isMonochrome() {
        return this == SKETCH;
    }

    /** The style with this id, or {@link #ANY} when it is unknown. */
    public static ImageStyle from(@Nullable String id) {
        for (ImageStyle style : values()) {
            if (style.id.equals(id) || style.name().equals(id)) {
                return style;
            }
        }
        return ANY;
    }
}
