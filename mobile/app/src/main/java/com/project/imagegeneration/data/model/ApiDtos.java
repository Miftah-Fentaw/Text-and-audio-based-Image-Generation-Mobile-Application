package com.project.imagegeneration.data.model;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Bodies and answers of the Media Hub server, as docs/api.md describes them. Read by Gson. */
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
        @SerializedName("is_anonymous")
        public boolean isAnonymous;
        @SerializedName("default_visibility")
        public String defaultVisibility;
    }

    /** Body of POST /api/test-sign-in. Debug builds only. */
    public static class TesterSignIn {
        @SerializedName("key")
        final String key;

        public TesterSignIn(String key) {
            this.key = key;
        }
    }

    /** Answer of POST /api/test-sign-in. */
    public static class TesterSession {
        @SerializedName("access_token")
        public String accessToken;
        @SerializedName("expires_in")
        public long expiresIn;
        @SerializedName("user")
        public Me user;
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
}
