package com.project.imagegeneration.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.model.Idea;
import com.project.imagegeneration.domain.repository.IdeaRepository;
import com.project.imagegeneration.domain.repository.LibraryRepository;
import com.project.imagegeneration.util.Dates;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class LocalLibraryRepository implements LibraryRepository {

    private static final String SAVED_IDEAS = "saved_ideas";
    private static final String CREATIONS = "creations";
    private static final String REMOVED = "removed_creations";

    private final Context context;
    private final IdeaRepository ideas;
    private final Gson gson = new Gson();

    private SharedPreferences preferences;
    private Set<String> savedIdeaIds = new LinkedHashSet<>();
    private Set<String> removedIds = new LinkedHashSet<>();

    private final MutableLiveData<List<Idea>> savedIdeas = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<HistoryItem>> creations = new MutableLiveData<>(new ArrayList<>());

    public LocalLibraryRepository(Context context, IdeaRepository ideas) {
        this.context = context.getApplicationContext();
        this.ideas = ideas;
    }

    @Override
    public void open(String userId) {
        preferences = context.getSharedPreferences("library_" + userId, Context.MODE_PRIVATE);
        savedIdeaIds = read(SAVED_IDEAS, new TypeToken<LinkedHashSet<String>>() { }.getType(), new LinkedHashSet<>());
        removedIds = read(REMOVED, new TypeToken<LinkedHashSet<String>>() { }.getType(), new LinkedHashSet<>());
        creations.setValue(read(CREATIONS, new TypeToken<ArrayList<HistoryItem>>() { }.getType(), new ArrayList<>()));
        publishSavedIdeas();
    }

    @Override
    public LiveData<List<Idea>> getSavedIdeas() {
        return savedIdeas;
    }

    @Override
    public void toggleSavedIdea(String ideaId) {
        if (!savedIdeaIds.remove(ideaId)) {
            savedIdeaIds.add(ideaId);
        }
        write(SAVED_IDEAS, savedIdeaIds);
        publishSavedIdeas();
    }

    @Override
    public LiveData<List<HistoryItem>> getCreations() {
        return creations;
    }

    @Override
    public void saveCreations(List<HistoryItem> newCreations) {
        Map<String, HistoryItem> byId = new LinkedHashMap<>();
        for (HistoryItem item : creations.getValue()) {
            byId.put(item.getId(), item);
        }
        for (HistoryItem item : newCreations) {
            if (!removedIds.contains(item.getId())) {
                byId.put(item.getId(), item);
            }
        }
        storeCreations(byId.values());
    }

    @Override
    public void removeCreation(String id) {
        removedIds.add(id);
        write(REMOVED, removedIds);
        List<HistoryItem> remaining = new ArrayList<>(creations.getValue());
        remaining.removeIf(item -> item.getId().equals(id));
        storeCreations(remaining);
    }

    @Override
    public void clearCreations() {
        for (HistoryItem item : creations.getValue()) {
            removedIds.add(item.getId());
        }
        write(REMOVED, removedIds);
        storeCreations(new ArrayList<>());
    }

    private void storeCreations(Collection<HistoryItem> items) {
        List<HistoryItem> sorted = new ArrayList<>(items);
        sorted.sort((a, b) -> Long.compare(Dates.parse(b.getCreatedAt()), Dates.parse(a.getCreatedAt())));
        write(CREATIONS, sorted);
        creations.setValue(sorted);
    }

    private void publishSavedIdeas() {
        List<Idea> saved = new ArrayList<>();
        for (String id : savedIdeaIds) {
            Idea idea = ideas.findById(id);
            if (idea != null) {
                saved.add(idea);
            }
        }
        savedIdeas.setValue(saved);
    }

    private <T> T read(String key, Type type, T fallback) {
        String json = preferences.getString(key, null);
        return json != null ? gson.fromJson(json, type) : fallback;
    }

    private void write(String key, Object value) {
        preferences.edit().putString(key, gson.toJson(value)).apply();
    }
}
