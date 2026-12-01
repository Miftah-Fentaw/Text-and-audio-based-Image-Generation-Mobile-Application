package com.project.imagegeneration.data.model;

import com.google.gson.annotations.SerializedName;

public class TextPromptDto {

    @SerializedName("prompt")
    private String prompt;

    public TextPromptDto(String prompt) {
        this.prompt = prompt;
    }

    public String getPrompt() {
        return prompt;
    }

    public void setPrompt(String prompt) {
        this.prompt = prompt;
    }
}
