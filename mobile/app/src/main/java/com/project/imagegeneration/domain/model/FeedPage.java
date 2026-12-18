package com.project.imagegeneration.domain.model;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Some images of Explore, and where the next ones start. */
public class FeedPage {

    private final List<PublicImage> items;
    @Nullable
    private final String nextCursor;

    public FeedPage(List<PublicImage> items, @Nullable String nextCursor) {
        this.items = new ArrayList<>(items);
        this.nextCursor = nextCursor;
    }

    public List<PublicImage> getItems() {
        return items;
    }

    /** Null on the last page. */
    @Nullable
    public String getNextCursor() {
        return nextCursor;
    }
}
