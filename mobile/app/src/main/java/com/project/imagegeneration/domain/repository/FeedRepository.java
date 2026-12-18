package com.project.imagegeneration.domain.repository;

import androidx.annotation.Nullable;

import com.project.imagegeneration.domain.model.ActivityPage;
import com.project.imagegeneration.domain.model.Creator;
import com.project.imagegeneration.domain.model.FeedPage;
import com.project.imagegeneration.domain.model.PublicImage;
import com.project.imagegeneration.domain.model.ReportedImage;

import java.util.List;

/** Explore: images people shared, with their prompts. Callbacks arrive on the main thread. */
public interface FeedRepository {

    /** How Explore is sorted. {@link #value} is what the server receives. */
    enum Sort {
        NEW("new"),
        TOP("top"),
        /** The ones the user gave a heart */
        LIKED("liked");

        public final String value;

        Sort(String value) {
            this.value = value;
        }
    }

    /**
     * @param query  words that have to be in the prompt, or null
     * @param userId only this person's images, or null for everyone
     * @param cursor null for the first page, else the cursor of the page before
     */
    void getFeed(Sort sort, @Nullable String query, @Nullable String userId, @Nullable String cursor,
                 ImageRepository.Callback<FeedPage> callback);

    void getImage(String id, ImageRepository.Callback<PublicImage> callback);

    /** The image as it was last loaded, without asking the server, or null. */
    @Nullable
    PublicImage peek(String id);

    void getCreator(String userId, ImageRepository.Callback<Creator> callback);

    /** @param reason one of sexual, violent, hateful, harassment, spam or other */
    void report(String id, String reason, ImageRepository.Callback<Void> callback);

    /** The shared images the user reported, newest report first. */
    void getReported(ImageRepository.Callback<List<ReportedImage>> callback);

    /** The image shows in Explore for the user again. */
    void takeBackReport(String id, ImageRepository.Callback<Void> callback);

    /**
     * Hearts other people gave the user's images, newest first.
     *
     * @param cursor null for the first page, else the cursor of the page before
     */
    void getActivity(@Nullable String cursor, ImageRepository.Callback<ActivityPage> callback);
}
