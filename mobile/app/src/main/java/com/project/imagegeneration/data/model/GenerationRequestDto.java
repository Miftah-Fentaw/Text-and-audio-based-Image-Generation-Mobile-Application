package com.project.imagegeneration.data.model;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Body of POST /api/generate/text. */
public class GenerationRequestDto {

    /** Already contains the words of the style. */
    @SerializedName("prompt")
    final String prompt;

    @SerializedName("negative_prompt")
    @Nullable
    final String negativePrompt;

    @SerializedName("style")
    final String style;

    @SerializedName("aspect_ratio")
    final String aspectRatio;

    /** "audio" when the words were spoken and turned into text on the phone. */
    @SerializedName("input_type")
    final String inputType;

    public GenerationRequestDto(String prompt, @Nullable String negativePrompt, String style, String aspectRatio,
                                String inputType) {
        this.prompt = prompt;
        this.negativePrompt = negativePrompt;
        this.style = style;
        this.aspectRatio = aspectRatio;
        this.inputType = inputType;
    }
}
