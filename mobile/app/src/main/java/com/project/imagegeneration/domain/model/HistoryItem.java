package com.project.imagegeneration.domain.model;

import androidx.annotation.Nullable;

/** A generated image. Stored with Gson, so new fields have to cope with being missing in old data. */
public class HistoryItem {

    private final String id;
    private final String promptText;
    private final String imageUrl;
    private final String createdAt;
    private final boolean fromVoice;
    @Nullable
    private final String style;
    @Nullable
    private final String aspectRatio;
    @Nullable
    private final String negativePrompt;

    public HistoryItem(String id, String promptText, String imageUrl, String createdAt, boolean fromVoice) {
        this(id, promptText, imageUrl, createdAt, fromVoice, null, null, null);
    }

    public HistoryItem(String id, String promptText, String imageUrl, String createdAt, boolean fromVoice,
                       @Nullable String style, @Nullable String aspectRatio, @Nullable String negativePrompt) {
        this.id = id;
        this.promptText = promptText;
        this.imageUrl = imageUrl;
        this.createdAt = createdAt;
        this.fromVoice = fromVoice;
        this.style = style;
        this.aspectRatio = aspectRatio;
        this.negativePrompt = negativePrompt;
    }

    public String getId() {
        return id;
    }

    /** The prompt as it was sent, with the words of the style. */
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

    public ImageStyle getStyle() {
        return ImageStyle.from(style);
    }

    public AspectRatio getRatio() {
        return AspectRatio.from(aspectRatio);
    }

    @Nullable
    public String getNegativePrompt() {
        return negativePrompt;
    }

    /** This item as the server describes it, keeping what only the phone knows. */
    public HistoryItem updatedWith(HistoryItem server) {
        return new HistoryItem(
                id,
                server.promptText != null ? server.promptText : promptText,
                server.imageUrl != null ? server.imageUrl : imageUrl,
                server.createdAt != null ? server.createdAt : createdAt,
                fromVoice || server.fromVoice,
                server.style != null ? server.style : style,
                server.aspectRatio != null ? server.aspectRatio : aspectRatio,
                server.negativePrompt != null ? server.negativePrompt : negativePrompt);
    }
}
