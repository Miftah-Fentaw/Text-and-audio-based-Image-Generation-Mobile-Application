package com.project.imagegeneration.domain.repository;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.model.Idea;

import java.util.List;
import java.util.Set;

/**
 * The signed in user's library: their images, hearts and saved ideas. The server keeps it; the
 * phone shows a copy at once and brings it up to date. Main thread only.
 */
public interface LibraryRepository {

    /** Says how a change on the server went. */
    interface Result {
        void onSuccess();

        void onError(String errorMessage);
    }

    /** Switches to the library of the given user, showing the copy on the phone first. */
    void open(String userId);

    /** Deletes the copy on the phone of the given user's library. */
    void forget(String userId);

    /** A change the server refused or never got, to tell the user once. Null when there is none. */
    LiveData<String> getProblem();

    void problemShown();

    /** Loads everything from the server. */
    void sync(@Nullable Result result);

    LiveData<List<Idea>> getSavedIdeas();

    void toggleSavedIdea(String ideaId);

    /** Finished images, newest first. */
    LiveData<List<HistoryItem>> getCreations();

    /** Adds new images and updates known ones. */
    void saveCreations(List<HistoryItem> creations);

    /** Deletes an image on the server too. */
    void removeCreation(String id);

    /** Deletes every image on the server too. */
    void clearCreations(@Nullable Result result);

    /** Shows the image in Explore, with its prompt, or takes it out. */
    void setShared(String id, boolean shared, @Nullable Result result);

    /** Ids of the images with a heart: the user's own, and public ones of other people. */
    LiveData<Set<String>> getFavorites();

    /** Gives an image a heart or takes it back, on the server too. */
    void toggleFavorite(String id);
}
