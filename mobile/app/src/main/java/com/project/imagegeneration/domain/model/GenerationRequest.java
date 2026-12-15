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

    /**
     * @param prompt         the words as the user typed or said them, without the style
     * @param negativePrompt what the image should not show, or null
     * @param fromVoice      the prompt was spoken
     */
    public GenerationRequest(String prompt, ImageStyle style, AspectRatio ratio,
                             @Nullable String negativePrompt, boolean fromVoice) {
        this.prompt = prompt.trim();
        this.style = style;
        this.ratio = ratio;
        this.negativePrompt = negativePrompt == null || negativePrompt.trim().isEmpty() ? null : negativePrompt.trim();
        this.fromVoice = fromVoice;
    }

    public String getPrompt() {
        return prompt;
    }

    /** The prompt that is sent: the words with the words of the style. */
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

    /** The same request, to make another image from it. */
    public static GenerationRequest from(HistoryItem item) {
        ImageStyle style = item.getStyle();
        return new GenerationRequest(style.removeFrom(item.getPromptText()), style, item.getRatio(),
                item.getNegativePrompt(), item.isFromVoice());
    }
}
