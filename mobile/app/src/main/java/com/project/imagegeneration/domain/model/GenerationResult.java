package com.project.imagegeneration.domain.model;

public class GenerationResult {

    private final String id;
    private final String prompt;
    private final String imageUrl;
    private final String status;
    private final String errorMessage;

    public GenerationResult(String id, String prompt, String imageUrl, String status, String errorMessage) {
        this.id = id;
        this.prompt = prompt;
        this.imageUrl = imageUrl;
        this.status = status;
        this.errorMessage = errorMessage;
    }

    public String getId() {
        return id;
    }

    public String getPrompt() {
        return prompt;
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
}
