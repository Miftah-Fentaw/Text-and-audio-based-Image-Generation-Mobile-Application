package com.project.imagegeneration.domain.model;

import androidx.annotation.Nullable;

/** An image someone shared in Explore, with the prompt that made it. */
public class PublicImage {

    private final String id;
    private final String prompt;
    @Nullable
    private final String negativePrompt;
    @Nullable
    private final String style;
    @Nullable
    private final String aspectRatio;
    private final boolean fromVoice;
    @Nullable
    private final String modelId;
    @Nullable
    private final String modelName;
    private final String imageUrl;
    private final String thumbnailUrl;
    private final int favoriteCount;
    /** Whether the user had given it a heart when it was loaded */
    private final boolean favoriteWhenLoaded;
    private final boolean mine;
    private final String authorId;
    private final String authorName;
    @Nullable
    private final String authorPhotoUrl;
    @Nullable
    private final String publishedAt;

    public PublicImage(String id, String prompt, @Nullable String negativePrompt, @Nullable String style,
                       @Nullable String aspectRatio, boolean fromVoice, @Nullable String modelId,
                       @Nullable String modelName, String imageUrl, @Nullable String thumbnailUrl, int favoriteCount,
                       boolean favoriteWhenLoaded, boolean mine, String authorId, String authorName, @Nullable String authorPhotoUrl,
                       @Nullable String publishedAt) {
        this.id = id;
        this.prompt = prompt;
        this.negativePrompt = negativePrompt;
        this.style = style;
        this.aspectRatio = aspectRatio;
        this.fromVoice = fromVoice;
        this.modelId = modelId;
        this.modelName = modelName;
        this.imageUrl = imageUrl;
        this.thumbnailUrl = thumbnailUrl != null && !thumbnailUrl.isEmpty() ? thumbnailUrl : imageUrl;
        this.favoriteCount = favoriteCount;
        this.favoriteWhenLoaded = favoriteWhenLoaded;
        this.mine = mine;
        this.authorId = authorId;
        this.authorName = authorName;
        this.authorPhotoUrl = authorPhotoUrl;
        this.publishedAt = publishedAt;
    }

    public String getId() {
        return id;
    }

    public String getPrompt() {
        return prompt;
    }

    @Nullable
    public String getNegativePrompt() {
        return negativePrompt;
    }

    public ImageStyle getStyle() {
        return ImageStyle.from(style);
    }

    public AspectRatio getRatio() {
        return AspectRatio.from(aspectRatio);
    }

    public boolean isFromVoice() {
        return fromVoice;
    }

    @Nullable
    public String getModelId() {
        return modelId;
    }

    @Nullable
    public String getModelName() {
        return modelName;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getThumbnailUrl() {
        return thumbnailUrl;
    }

    /** As the server counted it when the page was loaded. */
    public int getFavoriteCount() {
        return favoriteCount;
    }

    /** The count with the user's own heart as it is now, which may have changed since loading. */
    public int favoriteCountWith(boolean favoriteNow) {
        int count = favoriteCount + (favoriteNow ? 1 : 0) - (favoriteWhenLoaded ? 1 : 0);
        return Math.max(0, count);
    }

    public boolean isMine() {
        return mine;
    }

    public String getAuthorId() {
        return authorId;
    }

    public String getAuthorName() {
        return authorName;
    }

    @Nullable
    public String getAuthorPhotoUrl() {
        return authorPhotoUrl;
    }

    /** The author, for their avatar. */
    public User getAuthor() {
        return new User(authorId, authorName, "", authorPhotoUrl);
    }

    @Nullable
    public String getPublishedAt() {
        return publishedAt;
    }

    /** To make an image like this one. */
    public GenerationRequest toRequest() {
        return new GenerationRequest(prompt, getStyle(), getRatio(), negativePrompt, false, modelId, null);
    }
}
