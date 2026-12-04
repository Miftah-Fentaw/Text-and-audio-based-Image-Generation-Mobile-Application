package com.project.imagegeneration.domain.model;

import androidx.annotation.StringRes;

import com.project.imagegeneration.R;

/** What an idea is about. */
public enum Theme {
    ALL(R.string.theme_all),
    NATURE(R.string.theme_nature),
    ANIMALS(R.string.theme_animals),
    PLACES(R.string.theme_places),
    SPACE(R.string.theme_space),
    FANTASY(R.string.theme_fantasy),
    FOOD(R.string.theme_food);

    @StringRes
    public final int label;

    Theme(@StringRes int label) {
        this.label = label;
    }
}
