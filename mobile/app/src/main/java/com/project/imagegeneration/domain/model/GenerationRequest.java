package com.project.imagegeneration.domain.model;

import androidx.annotation.Nullable;

/** Everything the user chose for one image. */
public class GenerationRequest {

    private final String prompt;
    private final ImageStyle style;
    private final AspectRatio ratio;
    @Nullable
    private final String negativePrompt;
    private final boolean fromVoice;
    @Nullable
    private final String modelId;
    /** Null leaves it to the user's setting on the server. */
    @Nullable
    private final Boolean shared;

    public GenerationRequest(String prompt, ImageStyle style, AspectRatio ratio,
                             @Nullable String negativePrompt, boolean fromVoice) {
        this(prompt, style, ratio, negativePrompt, fromVoice, null, null);
    }

    /**
     * @param prompt         the words as the user typed or said them, without the style
     * @param negativePrompt what the image should not show, or null
     * @param fromVoice      the prompt was spoken
     * @param modelId        the model to use, or null for the server's default
     * @param shared         whether to show it in Explore, or null for the user's default
     */
    public GenerationRequest(String prompt, ImageStyle style, AspectRatio ratio, @Nullable String negativePrompt,
                             boolean fromVoice, @Nullable String modelId, @Nullable Boolean shared) {
        this.prompt = prompt.trim();
        this.style = style;
        this.ratio = ratio;
        this.negativePrompt = negativePrompt == null || negativePrompt.trim().isEmpty() ? null : negativePrompt.trim();
        this.fromVoice = fromVoice;
        this.modelId = modelId;
        this.shared = shared;
    }

    /** The user's words. The server adds the words of the style. */
    public String getPrompt() {
        return prompt;
    }

    /** The prompt with the words of the style, as the model receives it. */
    public String getFullPrompt() {
        return style.applyTo(prompt);
    }

    public ImageStyle getStyle() {
        return style;
    }

    public AspectRatio getRatio() {
        return ratio;
    }

    @Nullable
    public String getNegativePrompt() {
        return negativePrompt;
    }

    public boolean isFromVoice() {
        return fromVoice;
    }

    @Nullable
    public String getModelId() {
        return modelId;
    }

    @Nullable
    public Boolean getShared() {
        return shared;
    }

    /** The same choices with another model and sharing. */
    public GenerationRequest with(@Nullable String newModelId, @Nullable Boolean newShared) {
        return new GenerationRequest(prompt, style, ratio, negativePrompt, fromVoice, newModelId, newShared);
    }

    /** The same request, to make another image from it. Sharing is left to what the user chooses now. */
    public static GenerationRequest from(HistoryItem item) {
        ImageStyle style = item.getStyle();
        return new GenerationRequest(style.removeFrom(item.getPromptText()), style, item.getRatio(),
                item.getNegativePrompt(), item.isFromVoice(), item.getModelId(), null);
    }
}
