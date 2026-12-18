package com.project.imagegeneration.domain.model;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.project.imagegeneration.R;

import java.util.ArrayList;
import java.util.List;

/** An image model the server offers, such as FLUX or Imagen. */
public class AiModel {

    private final String id;
    private final String name;
    private final String description;
    /** Who runs it, such as "Replicate" */
    private final String provider;
    /** "fast", "standard" or "slow" */
    private final String speed;
    private final List<String> aspectRatios;
    private final boolean supportsNegativePrompt;

    public AiModel(String id, String name, String description, String provider, String speed,
                   @Nullable List<String> aspectRatios, boolean supportsNegativePrompt) {
        this.id = id;
        this.name = name;
        this.description = description != null ? description : "";
        this.provider = provider != null ? provider : "";
        this.speed = speed != null ? speed : "standard";
        this.aspectRatios = aspectRatios != null ? new ArrayList<>(aspectRatios) : new ArrayList<>();
        this.supportsNegativePrompt = supportsNegativePrompt;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getProvider() {
        return provider;
    }

    @StringRes
    public int getSpeedLabel() {
        switch (speed) {
            case "fast":
                return R.string.speed_fast;
            case "slow":
                return R.string.speed_slow;
            default:
                return R.string.speed_standard;
        }
    }

    public List<String> getAspectRatios() {
        return aspectRatios;
    }

    /** Whether the model makes this shape itself. Others are made in the nearest shape it has. */
    public boolean supports(AspectRatio ratio) {
        return aspectRatios.isEmpty() || aspectRatios.contains(ratio.value);
    }

    public boolean supportsNegativePrompt() {
        return supportsNegativePrompt;
    }
}
