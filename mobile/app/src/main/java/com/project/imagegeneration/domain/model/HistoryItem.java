package com.project.imagegeneration.domain.model;

public class HistoryItem {

    private final String id;
    private final String promptText;
    private final String imageUrl;
    private final String createdAt;
    private final boolean fromVoice;

    public HistoryItem(String id, String promptText, String imageUrl, String createdAt, boolean fromVoice) {
        this.id = id;
        this.promptText = promptText;
        this.imageUrl = imageUrl;
        this.createdAt = createdAt;
        this.fromVoice = fromVoice;
    }

    public String getId() {
        return id;
    }

    public String getPromptText() {
        return promptText;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    /** True when the prompt was spoken, false when it was typed. */
    public boolean isFromVoice() {
        return fromVoice;
    }
}
