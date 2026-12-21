package media.mint.app.domain.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The look of a generated image, from the server's styles table. {@link #getId()} is what the server
 * receives. The styles the server offers are kept here too, so a style can be found by its id
 * anywhere, such as for an image made earlier.
 */
public final class ImageStyle {

    /** The style that lets the AI choose the look */
    public static final String AUTO_ID = "auto";

    private static volatile Map<String, ImageStyle> offered = Collections.emptyMap();

    private final String id;
    private final String name;
    private final String description;
    @Nullable
    private final String promptWords;
    private final boolean monochrome;
    @Nullable
    private final String pictureUrl;

    public ImageStyle(String id, String name, @Nullable String description, @Nullable String promptWords,
                      boolean monochrome, @Nullable String pictureUrl) {
        this.id = id;
        this.name = name;
        this.description = description != null ? description : "";
        this.promptWords = promptWords != null && !promptWords.trim().isEmpty() ? promptWords.trim() : null;
        this.monochrome = monochrome;
        this.pictureUrl = pictureUrl;
    }

    /** Keeps the styles the server offers, for {@link #from(String)}. */
    public static void offer(List<ImageStyle> styles) {
        Map<String, ImageStyle> byId = new LinkedHashMap<>();
        for (ImageStyle style : styles) {
            byId.put(style.id, style);
        }
        offered = Collections.unmodifiableMap(byId);
    }

    /** The styles the server offers, in its order. Empty until they are loaded. */
    public static List<ImageStyle> offered() {
        return new ArrayList<>(offered.values());
    }

    /**
     * The style with this id. One the server doesn't offer (any more) is made from the id alone, so
     * images made with it still show a name.
     */
    public static ImageStyle from(@Nullable String id) {
        String key = id == null || id.trim().isEmpty() ? AUTO_ID : id.trim();
        ImageStyle style = offered.get(key);
        return style != null ? style : new ImageStyle(key, nameFrom(key), null, null, false, null);
    }

    public static ImageStyle auto() {
        return from(AUTO_ID);
    }

    /** "pixel_art" → "Pixel art" */
    static String nameFrom(String id) {
        String words = id.replace('_', ' ').replace('-', ' ').trim();
        return words.isEmpty() ? id : words.substring(0, 1).toUpperCase(Locale.ROOT) + words.substring(1);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    /** One line about the look */
    public String getDescription() {
        return description;
    }

    /** The words the server adds to the prompt for this look, or null for {@link #AUTO_ID} */
    @Nullable
    public String getPromptWords() {
        return promptWords;
    }

    /** A picture of the look, made by AI, or null */
    @Nullable
    public String getPictureUrl() {
        return pictureUrl;
    }

    public boolean isAuto() {
        return AUTO_ID.equals(id);
    }

    /** Whether pictures in this style are shown without colours, like a pencil drawing. */
    public boolean isMonochrome() {
        return monochrome;
    }

    /** The prompt with the words that ask for this look, as the server sends it to the model. */
    public String applyTo(String prompt) {
        return promptWords == null ? prompt.trim() : prompt.trim() + ", " + promptWords;
    }

    /** The prompt without the words this style added to it, so it can be written again. */
    public String removeFrom(String prompt) {
        String trimmed = prompt.trim();
        if (promptWords != null
                && trimmed.toLowerCase(Locale.ROOT).endsWith(", " + promptWords.toLowerCase(Locale.ROOT))) {
            return trimmed.substring(0, trimmed.length() - promptWords.length() - 2).trim();
        }
        return trimmed;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof ImageStyle && id.equals(((ImageStyle) other).id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @NonNull
    @Override
    public String toString() {
        return id;
    }
}
