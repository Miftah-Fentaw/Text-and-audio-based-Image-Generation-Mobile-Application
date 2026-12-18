package com.project.imagegeneration.domain.model;

import androidx.annotation.Nullable;

/** What anyone can see about a person who shares images. */
public class Creator {

    private final String id;
    private final String name;
    @Nullable
    private final String photoUrl;
    private final int publicImages;
    private final int favoritesReceived;
    @Nullable
    private final String joinedAt;

    public Creator(String id, String name, @Nullable String photoUrl, int publicImages, int favoritesReceived,
                   @Nullable String joinedAt) {
        this.id = id;
        this.name = name;
        this.photoUrl = photoUrl;
        this.publicImages = publicImages;
        this.favoritesReceived = favoritesReceived;
        this.joinedAt = joinedAt;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public User asUser() {
        return new User(id, name, "", photoUrl);
    }

    public int getPublicImages() {
        return publicImages;
    }

    public int getFavoritesReceived() {
        return favoritesReceived;
    }

    @Nullable
    public String getJoinedAt() {
        return joinedAt;
    }
}
