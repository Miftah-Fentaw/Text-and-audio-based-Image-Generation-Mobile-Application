package com.project.imagegeneration.domain.model;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Some hearts on the user's images, and where the next ones start. */
public class ActivityPage {

    private final List<Activity> items;
    @Nullable
    private final String nextCursor;

    public ActivityPage(List<Activity> items, @Nullable String nextCursor) {
        this.items = new ArrayList<>(items);
        this.nextCursor = nextCursor;
    }

    public List<Activity> getItems() {
        return items;
    }

    /** Null on the last page. */
    @Nullable
    public String getNextCursor() {
        return nextCursor;
    }
}
