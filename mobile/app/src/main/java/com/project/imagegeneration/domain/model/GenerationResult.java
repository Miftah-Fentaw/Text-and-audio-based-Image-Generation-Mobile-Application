package com.project.imagegeneration.domain.model;

import androidx.annotation.Nullable;

/** A finished image as the server returned it. */
public class GenerationResult {

    private final String id;
    @Nullable
    private final String prompt;
    private final String imageUrl;
    @Nullable
    private final String createdAt;

    public GenerationResult(String id, @Nullable String prompt, String imageUrl, @Nullable String createdAt) {
        this.id = id;
        this.prompt = prompt;
        this.imageUrl = imageUrl;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    /** For a voice prompt, the words the server heard. Null when the server did not say. */
    @Nullable
    public String getPrompt() {
        return prompt;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    @Nullable
    public String getCreatedAt() {
        return createdAt;
    }
}
