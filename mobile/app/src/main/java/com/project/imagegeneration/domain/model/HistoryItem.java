package com.project.imagegeneration.domain.model;

import androidx.annotation.Nullable;

/**
 * One of the user's generated images, as the server keeps it. Cached on the phone with Gson, so
 * new fields have to cope with being missing in older cached data.
 */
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
    /** A smaller copy for grids. May be missing in older data. */
    @Nullable
    private final String thumbnailUrl;
    @Nullable
    private final String modelId;
    @Nullable
    private final String modelName;
    /** Shared in Explore, where anyone can see it with its prompt */
    private final boolean isPublic;
    private final int favoriteCount;

    public HistoryItem(String id, String promptText, String imageUrl, String createdAt, boolean fromVoice) {
        this(id, promptText, imageUrl, createdAt, fromVoice, null, null, null);
    }

    public HistoryItem(String id, String promptText, String imageUrl, String createdAt, boolean fromVoice,
                       @Nullable String style, @Nullable String aspectRatio, @Nullable String negativePrompt) {
        this(id, promptText, imageUrl, createdAt, fromVoice, style, aspectRatio, negativePrompt,
                null, null, null, false, 0);
    }

    public HistoryItem(String id, String promptText, String imageUrl, String createdAt, boolean fromVoice,
                       @Nullable String style, @Nullable String aspectRatio, @Nullable String negativePrompt,
                       @Nullable String thumbnailUrl, @Nullable String modelId, @Nullable String modelName,
                       boolean isPublic, int favoriteCount) {
        this.id = id;
        this.promptText = promptText;
        this.imageUrl = imageUrl;
        this.createdAt = createdAt;
        this.fromVoice = fromVoice;
        this.style = style;
        this.aspectRatio = aspectRatio;
        this.negativePrompt = negativePrompt;
        this.thumbnailUrl = thumbnailUrl;
        this.modelId = modelId;
        this.modelName = modelName;
        this.isPublic = isPublic;
        this.favoriteCount = favoriteCount;
    }

    public String getId() {
        return id;
    }

    /** The user's words, without the words of the style. */
    public String getPromptText() {
        return promptText;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    /** The small copy for grids, or the full image when there is none. */
    public String getThumbnailUrl() {
        return thumbnailUrl != null ? thumbnailUrl : imageUrl;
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

    @Nullable
    public String getModelId() {
        return modelId;
    }

    @Nullable
    public String getModelName() {
        return modelName;
    }

    public boolean isPublic() {
        return isPublic;
    }

    /** Hearts from everyone, the user's own included. */
    public int getFavoriteCount() {
        return favoriteCount;
    }

    /** The same image, shared in Explore or not. */
    public HistoryItem withPublic(boolean shared) {
        return new HistoryItem(id, promptText, imageUrl, createdAt, fromVoice, style, aspectRatio, negativePrompt,
                thumbnailUrl, modelId, modelName, shared, favoriteCount);
    }

    public HistoryItem withFavoriteCount(int count) {
        return new HistoryItem(id, promptText, imageUrl, createdAt, fromVoice, style, aspectRatio, negativePrompt,
                thumbnailUrl, modelId, modelName, isPublic, Math.max(0, count));
    }
}
