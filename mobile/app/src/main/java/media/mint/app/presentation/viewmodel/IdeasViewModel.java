package media.mint.app.presentation.viewmodel;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;

import media.mint.app.domain.model.AppContent;
import media.mint.app.domain.model.Idea;
import media.mint.app.util.ServiceLocator;

import java.util.ArrayList;
import java.util.List;

/** The ideas from the server that match the search and the chosen theme. */
public class IdeasViewModel extends ViewModel {
    private final MediatorLiveData<List<Idea>> results = new MediatorLiveData<>();
    private String query = "";
    /** Null for every theme */
    @Nullable
    private String themeId;

    public IdeasViewModel() {
        // Again whenever newer content arrives
        results.addSource(ServiceLocator.content().observe(), content -> update());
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

    @Nullable
    public String getThemeId() {
        return themeId;
    }

    /** Null shows every theme. */
    public void setThemeId(@Nullable String themeId) {
        this.themeId = themeId;
        update();
    }

    private void update() {
        AppContent content = ServiceLocator.content().getContent();
        if (themeId != null && content.findTheme(themeId) == null) {
            // The theme isn't offered any more
            themeId = null;
        }
        List<Idea> matching = new ArrayList<>();
        for (Idea idea : content.getIdeas()) {
            if (idea.matches(query, themeId)) {
                matching.add(idea);
            }
        }
        results.setValue(matching);
    }
}
