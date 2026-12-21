package media.mint.app.domain.model;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import media.mint.app.R;

import java.util.ArrayList;
import java.util.List;

/** An image model the server knows, such as FLUX or Imagen. Only available ones can be chosen. */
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
    private final boolean available;
    @Nullable
    private final String needs;

    public AiModel(String id, String name, String description, String provider, String speed,
                   @Nullable List<String> aspectRatios, boolean supportsNegativePrompt) {
        this(id, name, description, provider, speed, aspectRatios, supportsNegativePrompt, true, null);
    }

    /**
     * @param available whether the server has it set up, so it can be chosen
     * @param needs     what the server's .env needs for it, such as "OPENAI_API_KEY"
     */
    public AiModel(String id, String name, String description, String provider, String speed,
                   @Nullable List<String> aspectRatios, boolean supportsNegativePrompt, boolean available,
                   @Nullable String needs) {
        this.id = id;
        this.name = name;
        this.description = description != null ? description : "";
        this.provider = provider != null ? provider : "";
        this.speed = speed != null ? speed : "standard";
        this.aspectRatios = aspectRatios != null ? new ArrayList<>(aspectRatios) : new ArrayList<>();
        this.supportsNegativePrompt = supportsNegativePrompt;
        this.available = available;
        this.needs = needs != null && !needs.trim().isEmpty() ? needs.trim() : null;
    }

    /** Whether the server can make images with it now. The others are shown but can't be chosen. */
    public boolean isAvailable() {
        return available;
    }

    /** What the server's .env needs before it can be used, such as "OPENAI_API_KEY", or null */
    @Nullable
    public String getNeeds() {
        return needs;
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
