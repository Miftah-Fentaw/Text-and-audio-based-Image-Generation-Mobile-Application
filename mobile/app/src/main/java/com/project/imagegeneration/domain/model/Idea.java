package com.project.imagegeneration.domain.model;

import androidx.annotation.DrawableRes;

import java.util.Locale;

/** A prompt to start from. */
public class Idea {
    private final String id;
    private final String title;
    private final String prompt;
    private final Theme theme;
    private final ImageStyle style;
    @DrawableRes
    private final int picture;

    public Idea(String id, String title, String prompt, Theme theme, ImageStyle style, @DrawableRes int picture) {
        this.id = id;
        this.title = title;
        this.prompt = prompt;
        this.theme = theme;
        this.style = style;
        this.picture = picture;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getPrompt() {
        return prompt;
    }

    public Theme getTheme() {
        return theme;
    }

    /** The look that suits this prompt best. */
    public ImageStyle getStyle() {
        return style;
    }

    /** A drawing of the idea. It is not a generated image. */
    @DrawableRes
    public int getPicture() {
        return picture;
    }

    /** True when the idea is about the theme and every word of the query appears in its text. */
    public boolean matches(String query, Theme wanted) {
        if (wanted != Theme.ALL && wanted != theme) {
            return false;
        }
        String text = (title + " " + prompt).toLowerCase(Locale.ROOT);
        for (String word : query.trim().toLowerCase(Locale.ROOT).split("\\s+")) {
            if (!text.contains(word)) {
                return false;
            }
        }
        return true;
    }
}
