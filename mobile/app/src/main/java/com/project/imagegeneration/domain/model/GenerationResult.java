package com.project.imagegeneration.domain.model;

/** A finished image as the server returned it. */
public class GenerationResult {

    private final HistoryItem item;

    public GenerationResult(HistoryItem item) {
        this.item = item;
    }

    /** The image as it is now kept on the server. For a recording, its prompt is what the server heard. */
    public HistoryItem getItem() {
        return item;
    }
}
