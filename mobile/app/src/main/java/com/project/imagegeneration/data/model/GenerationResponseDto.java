package com.project.imagegeneration.data.model;

import com.google.gson.annotations.SerializedName;

public class GenerationResponseDto {

    @SerializedName("id")
    private String id;

    @SerializedName("prompt_text")
    private String promptText;

    @SerializedName("image_url")
    private String imageUrl;

    @SerializedName("status")
    private String status;

    @SerializedName("error_message")
    private String errorMessage;

    @SerializedName("created_at")
    private String createdAt;

    public String getId() {
        return id;
    }

    public String getPromptText() {
        return promptText;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getStatus() {
        return status;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
