package media.mint.app.domain.model;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** A prompt to start from, from the server's ideas table. */
public class Idea {
    private final String id;
    private final String title;
    private final String prompt;
    @Nullable
    private final String themeId;
    private final String styleId;
    private final AspectRatio aspectRatio;
    private final List<String> tags;
    @Nullable
    private final String pictureUrl;

    public Idea(String id, String title, String prompt, @Nullable String themeId, @Nullable String styleId,
                @Nullable String aspectRatio, @Nullable List<String> tags, @Nullable String pictureUrl) {
        this.id = id;
        this.title = title;
        this.prompt = prompt;
        this.themeId = themeId;
        this.styleId = styleId != null ? styleId : ImageStyle.AUTO_ID;
        this.aspectRatio = AspectRatio.from(aspectRatio);
        this.tags = tags != null ? new ArrayList<>(tags) : new ArrayList<>();
        this.pictureUrl = pictureUrl;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getPrompt() {
        return prompt;
    }

    /** The id of its theme, or null */
    @Nullable
    public String getThemeId() {
        return themeId;
    }

    /** The look that suits this prompt best. */
    public ImageStyle getStyle() {
        return ImageStyle.from(styleId);
    }

    /** The shape that suits it best. */
    public AspectRatio getAspectRatio() {
        return aspectRatio;
    }

    public List<String> getTags() {
        return Collections.unmodifiableList(tags);
    }

    /** A picture made by AI from this prompt, or null */
    @Nullable
    public String getPictureUrl() {
        return pictureUrl;
    }

    /**
     * True when the idea is about the theme (null for every theme) and every word of the query
     * appears in its title, prompt or tags.
     */
    public boolean matches(String query, @Nullable String wantedThemeId) {
        if (wantedThemeId != null && !wantedThemeId.equals(themeId)) {
            return false;
        }
        StringBuilder text = new StringBuilder(title).append(' ').append(prompt);
        for (String tag : tags) {
            text.append(' ').append(tag);
        }
        String haystack = text.toString().toLowerCase(Locale.ROOT);
        for (String word : query.trim().toLowerCase(Locale.ROOT).split("\\s+")) {
            if (!haystack.contains(word)) {
                return false;
            }
        }
        return true;
    }
}
