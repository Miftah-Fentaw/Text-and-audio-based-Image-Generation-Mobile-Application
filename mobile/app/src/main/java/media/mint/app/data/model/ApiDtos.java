package media.mint.app.data.model;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Bodies and answers of the Mint server, as docs/api.md describes them. Read by Gson. */
public final class ApiDtos {

    private ApiDtos() {
    }

    /** Answer of GET /, the health check. */
    public static class Health {
        @SerializedName("status")
        public String status;
        @SerializedName("message")
        public String message;
        @SerializedName("models")
        public int models;
    }

    // Making images

    /** Body of POST /api/generate/text. */
    public static class GenerationRequest {
        @SerializedName("prompt")
        final String prompt;
        @SerializedName("negative_prompt")
        @Nullable
        final String negativePrompt;
        @SerializedName("style")
        final String style;
        @SerializedName("aspect_ratio")
        final String aspectRatio;
        @SerializedName("model")
        @Nullable
        final String model;
        @SerializedName("visibility")
        @Nullable
        final String visibility;
        /** "audio" when the words were spoken and turned into text on the phone */
        @SerializedName("input_type")
        final String inputType;

        public GenerationRequest(String prompt, @Nullable String negativePrompt, String style, String aspectRatio,
                                 @Nullable String model, @Nullable String visibility, String inputType) {
            this.prompt = prompt;
            this.negativePrompt = negativePrompt;
            this.style = style;
            this.aspectRatio = aspectRatio;
            this.model = model;
            this.visibility = visibility;
            this.inputType = inputType;
        }
    }

    public static class ModelRef {
        @SerializedName("id")
        public String id;
        @SerializedName("name")
        public String name;
        @SerializedName("provider")
        public String provider;
    }

    /** One generation, as the generation endpoints and the history return it. */
    public static class Generation {
        @SerializedName("id")
        public String id;
        @SerializedName("status")
        public String status;
        @SerializedName("input_type")
        public String inputType;
        @SerializedName("prompt")
        public String prompt;
        @SerializedName("negative_prompt")
        public String negativePrompt;
        @SerializedName("style")
        public String style;
        @SerializedName("aspect_ratio")
        public String aspectRatio;
        @SerializedName("model")
        public ModelRef model;
        @SerializedName("visibility")
        public String visibility;
        @SerializedName("image_url")
        public String imageUrl;
        @SerializedName("thumbnail_url")
        public String thumbnailUrl;
        @SerializedName("error_message")
        public String errorMessage;
        @SerializedName("favorite_count")
        public int favoriteCount;
        @SerializedName("is_favorite")
        public boolean isFavorite;
        @SerializedName("created_at")
        public String createdAt;
    }

    public static class GenerationPage {
        @SerializedName("items")
        public List<Generation> items;
        @SerializedName("next_cursor")
        public String nextCursor;
    }

    public static class Visibility {
        @SerializedName("visibility")
        final String visibility;

        public Visibility(boolean shared) {
            this.visibility = shared ? "public" : "private";
        }
    }

    // Models

    public static class Model {
        @SerializedName("id")
        public String id;
        @SerializedName("name")
        public String name;
        @SerializedName("description")
        public String description;
        @SerializedName("provider")
        public String provider;
        @SerializedName("speed")
        public String speed;
        @SerializedName("aspect_ratios")
        public List<String> aspectRatios;
        @SerializedName("supports_negative_prompt")
        public boolean supportsNegativePrompt;
        /** Whether it can be chosen. Servers from before this field offered only models they had set up. */
        @SerializedName("available")
        public Boolean available;
        /** What the server's .env needs for it, such as "OPENAI_API_KEY" */
        @SerializedName("needs")
        public String needs;
    }

    public static class Models {
        @SerializedName("items")
        public List<Model> items;
        @SerializedName("default")
        public String defaultId;
        @SerializedName("voice")
        public boolean voice;
    }

    // Explore

    public static class Author {
        @SerializedName("id")
        public String id;
        @SerializedName("name")
        public String name;
        @SerializedName("avatar_url")
        public String avatarUrl;
    }

    public static class PublicImage {
        @SerializedName("id")
        public String id;
        @SerializedName("prompt")
        public String prompt;
        @SerializedName("negative_prompt")
        public String negativePrompt;
        @SerializedName("style")
        public String style;
        @SerializedName("aspect_ratio")
        public String aspectRatio;
        @SerializedName("input_type")
        public String inputType;
        @SerializedName("model")
        public ModelRef model;
        @SerializedName("image_url")
        public String imageUrl;
        @SerializedName("thumbnail_url")
        public String thumbnailUrl;
        @SerializedName("favorite_count")
        public int favoriteCount;
        @SerializedName("is_favorite")
        public boolean isFavorite;
        @SerializedName("is_mine")
        public boolean isMine;
        @SerializedName("author")
        public Author author;
        @SerializedName("published_at")
        public String publishedAt;
    }

    public static class FeedPage {
        @SerializedName("items")
        public List<PublicImage> items;
        @SerializedName("next_cursor")
        public String nextCursor;
    }

    public static class Profile {
        @SerializedName("id")
        public String id;
        @SerializedName("name")
        public String name;
        @SerializedName("avatar_url")
        public String avatarUrl;
        @SerializedName("public_images")
        public int publicImages;
        @SerializedName("favorites_received")
        public int favoritesReceived;
        @SerializedName("joined_at")
        public String joinedAt;
    }

    public static class Report {
        @SerializedName("reason")
        final String reason;

        public Report(String reason) {
            this.reason = reason;
        }
    }

    /** One item of GET /api/reports. */
    public static class Reported {
        @SerializedName("image")
        public PublicImage image;
        @SerializedName("reason")
        public String reason;
        @SerializedName("reported_at")
        public String reportedAt;
    }

    public static class ReportedList {
        @SerializedName("items")
        public List<Reported> items;
    }

    /** One item of GET /api/me/activity: a heart someone gave one of the user's images. */
    public static class Activity {
        @SerializedName("image_id")
        public String imageId;
        @SerializedName("prompt")
        public String prompt;
        @SerializedName("thumbnail_url")
        public String thumbnailUrl;
        @SerializedName("is_public")
        public boolean isPublic;
        @SerializedName("by")
        public Author by;
        @SerializedName("at")
        public String at;
    }

    public static class ActivityPage {
        @SerializedName("items")
        public List<Activity> items;
        @SerializedName("next_cursor")
        public String nextCursor;
    }

    // Library

    /** Answer of PUT and DELETE /api/favorites/{id}. */
    public static class Favorite {
        @SerializedName("id")
        public String id;
        @SerializedName("is_favorite")
        public boolean isFavorite;
        @SerializedName("favorite_count")
        public int favoriteCount;
    }

    public static class Ids {
        @SerializedName("ids")
        public List<String> ids;
    }

    // Account

    public static class Me {
        @SerializedName("id")
        public String id;
        @SerializedName("name")
        public String name;
        @SerializedName("email")
        public String email;
        @SerializedName("avatar_url")
        public String avatarUrl;
        @SerializedName("default_visibility")
        public String defaultVisibility;
    }

    /** Body of PATCH /api/me. Fields left null are not changed. */
    public static class MeUpdate {
        @SerializedName("name")
        @Nullable
        final String name;
        @SerializedName("default_visibility")
        @Nullable
        final String defaultVisibility;

        public MeUpdate(@Nullable String name, @Nullable Boolean defaultPublic) {
            this.name = name;
            this.defaultVisibility = defaultPublic == null ? null : (defaultPublic ? "public" : "private");
        }
    }

    // The app's content: GET /api/content

    public static class Theme {
        @SerializedName("id")
        public String id;
        @SerializedName("name")
        public String name;
        @SerializedName("description")
        public String description;
    }

    public static class Style {
        @SerializedName("id")
        public String id;
        @SerializedName("name")
        public String name;
        @SerializedName("description")
        public String description;
        @SerializedName("prompt_words")
        public String promptWords;
        @SerializedName("monochrome")
        public boolean monochrome;
        @SerializedName("picture_url")
        public String pictureUrl;
    }

    public static class Idea {
        @SerializedName("id")
        public String id;
        @SerializedName("title")
        public String title;
        @SerializedName("prompt")
        public String prompt;
        @SerializedName("theme")
        public String theme;
        @SerializedName("style")
        public String style;
        @SerializedName("aspect_ratio")
        public String aspectRatio;
        @SerializedName("tags")
        public List<String> tags;
        @SerializedName("picture_url")
        public String pictureUrl;
    }

    public static class Tip {
        @SerializedName("id")
        public String id;
        @SerializedName("title")
        public String title;
        @SerializedName("body")
        public String body;
        @SerializedName("before")
        public String before;
        @SerializedName("after")
        public String after;
    }

    public static class PromptWordGroup {
        @SerializedName("id")
        public String id;
        @SerializedName("name")
        public String name;
        @SerializedName("kind")
        public String kind;
        @SerializedName("words")
        public List<String> words;
    }

    public static class Content {
        @SerializedName("themes")
        public List<Theme> themes;
        @SerializedName("styles")
        public List<Style> styles;
        @SerializedName("ideas")
        public List<Idea> ideas;
        @SerializedName("tips")
        public List<Tip> tips;
        @SerializedName("prompt_words")
        public List<PromptWordGroup> promptWords;
    }

    /** What the phone keeps of the content: the answer and its ETag. */
    public static class ContentCache {
        @SerializedName("etag")
        public String etag;
        @SerializedName("content")
        public Content content;

        public ContentCache(String etag, Content content) {
            this.etag = etag;
            this.content = content;
        }
    }
}
