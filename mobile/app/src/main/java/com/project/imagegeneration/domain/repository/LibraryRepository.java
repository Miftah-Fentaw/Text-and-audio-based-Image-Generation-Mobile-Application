package com.project.imagegeneration.domain.repository;

import androidx.lifecycle.LiveData;

import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.model.Idea;

import java.util.List;
import java.util.Set;

/** What the signed in user keeps on this phone: generated images, favourites and saved ideas. Main thread only. */
public interface LibraryRepository {
    /** Switches to the data of the given user. */
    void open(String userId);

    /** Deletes everything kept for the given user. */
    void forget(String userId);

    LiveData<List<Idea>> getSavedIdeas();

    void toggleSavedIdea(String ideaId);

    /** Newest first. */
    LiveData<List<HistoryItem>> getCreations();

    /** Adds new creations and updates known ones. Creations the user removed stay removed. */
    void saveCreations(List<HistoryItem> creations);

    void removeCreation(String id);

    void clearCreations();

    /** Ids of the images marked with a heart. */
    LiveData<Set<String>> getFavorites();

    void toggleFavorite(String id);
}
