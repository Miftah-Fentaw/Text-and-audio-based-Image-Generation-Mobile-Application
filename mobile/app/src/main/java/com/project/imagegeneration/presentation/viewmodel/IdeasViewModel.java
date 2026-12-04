package com.project.imagegeneration.presentation.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.project.imagegeneration.domain.model.Idea;
import com.project.imagegeneration.domain.model.Theme;
import com.project.imagegeneration.util.ServiceLocator;

import java.util.ArrayList;
import java.util.List;

public class IdeasViewModel extends ViewModel {
    private final MutableLiveData<List<Idea>> results = new MutableLiveData<>();
    private String query = "";
    private Theme theme = Theme.ALL;

    public IdeasViewModel() {
        update();
    }

    public LiveData<List<Idea>> getResults() {
        return results;
    }

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query;
        update();
    }

    public Theme getTheme() {
        return theme;
    }

    public void setTheme(Theme theme) {
        this.theme = theme;
        update();
    }

    private void update() {
        List<Idea> matching = new ArrayList<>();
        for (Idea idea : ServiceLocator.ideas().getIdeas()) {
            if (idea.matches(query, theme)) {
                matching.add(idea);
            }
        }
        results.setValue(matching);
    }
}
