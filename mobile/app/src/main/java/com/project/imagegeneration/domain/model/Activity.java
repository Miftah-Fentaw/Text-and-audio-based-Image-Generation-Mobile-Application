package com.project.imagegeneration.domain.model;

import androidx.annotation.Nullable;

/** Someone gave one of the user's images a heart. */
public class Activity {

    private final String imageId;
    private final String prompt;
    private final String thumbnailUrl;
    private final boolean imagePublic;
    private final String byId;
    private final String byName;
    @Nullable
    private final String byPhotoUrl;
    private final String at;

    public Activity(String imageId, String prompt, String thumbnailUrl, boolean imagePublic, String byId,
                    String byName, @Nullable String byPhotoUrl, String at) {
        this.imageId = imageId;
        this.prompt = prompt;
        this.thumbnailUrl = thumbnailUrl;
        this.imagePublic = imagePublic;
        this.byId = byId;
        this.byName = byName;
        this.byPhotoUrl = byPhotoUrl;
        this.at = at;
    }

    public String getImageId() {
        return imageId;
    }

    public String getPrompt() {
        return prompt;
    }

    public String getThumbnailUrl() {
        return thumbnailUrl;
    }

    /** Whether the image is still shared in Explore. */
    public boolean isImagePublic() {
        return imagePublic;
    }

    /** Who gave the heart, for their avatar and their page. */
    public User getBy() {
        return new User(byId, byName, "", byPhotoUrl);
    }

    /** When, as ISO 8601. */
    public String getAt() {
        return at;
    }

    /** The same heart, for lists that compare items. */
    public String getKey() {
        return imageId + "/" + byId;
    }
}
