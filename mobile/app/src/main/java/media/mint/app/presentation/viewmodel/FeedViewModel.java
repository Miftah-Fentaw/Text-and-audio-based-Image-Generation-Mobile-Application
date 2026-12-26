package media.mint.app.presentation.viewmodel;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import media.mint.app.domain.model.FeedPage;
import media.mint.app.domain.model.PublicImage;
import media.mint.app.domain.repository.FeedRepository;
import media.mint.app.domain.repository.ImageRepository;
import media.mint.app.presentation.state.UiState;
import media.mint.app.util.ServiceLocator;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Images people shared, a page at a time. Used by Explore, and by a creator's page with their id.
 * Answers to requests that were overtaken, by another sort or search, are dropped.
 */
public class FeedViewModel extends ViewModel {

    private final FeedRepository feed = ServiceLocator.feed();
    private final MutableLiveData<List<PublicImage>> images = new MutableLiveData<>(new ArrayList<>());
    /** The first page: loading, failed or loaded */
    private final MutableLiveData<UiState<Void>> state = new MutableLiveData<>(UiState.idle());
    private final MutableLiveData<Boolean> loadingMore = new MutableLiveData<>(false);

    private FeedRepository.Sort sort = FeedRepository.Sort.NEW;
    /** Explore shows ideas to start from instead of images */
    private boolean showingIdeas;
    private String query = "";
    @Nullable
    private String userId;
    @Nullable
    private String nextCursor;
    private boolean loaded;
    /** Counts requests, so late answers to older ones are ignored */
    private int round;

    public LiveData<List<PublicImage>> getImages() {
        return images;
    }

    public LiveData<UiState<Void>> getState() {
        return state;
    }

    public LiveData<Boolean> isLoadingMore() {
        return loadingMore;
    }

    public FeedRepository.Sort getSort() {
        return sort;
    }

    public boolean isShowingIdeas() {
        return showingIdeas;
    }

    public void setShowingIdeas(boolean ideas) {
        showingIdeas = ideas;
    }

    public String getQuery() {
        return query;
    }

    /** Only this person's images. Call before the first load. */
    public void setUserId(@Nullable String userId) {
        this.userId = userId;
    }

    public void setSort(FeedRepository.Sort newSort) {
        if (newSort != sort) {
            sort = newSort;
            refresh();
        }
    }

    public void setQuery(String newQuery) {
        String trimmed = newQuery.trim();
        if (!trimmed.equals(query)) {
            query = trimmed;
            refresh();
        }
    }

    public boolean hasMore() {
        return nextCursor != null;
    }

    /** Loads the first page once. */
    public void loadIfNeeded() {
        if (!loaded && !isLoading()) {
            refresh();
        }
    }

    /** The connection is back: loads what couldn't be loaded without it. */
    public void reloadIfFailed() {
        UiState<Void> current = state.getValue();
        if (current != null && current.getStatus() == UiState.Status.ERROR) {
            refresh();
        }
    }

    /** Starts again from the first page. What is shown stays until it arrives. */
    public void refresh() {
        int current = ++round;
        state.setValue(UiState.loading());
        loadingMore.setValue(false);
        feed.getFeed(sort, query, userId, null, new ImageRepository.Callback<FeedPage>() {
            @Override
            public void onSuccess(FeedPage page) {
                if (current != round) {
                    return;
                }
                loaded = true;
                nextCursor = page.getNextCursor();
                images.setValue(page.getItems());
                state.setValue(UiState.success(null));
            }

            @Override
            public void onError(String errorMessage) {
                if (current == round) {
                    state.setValue(UiState.error(errorMessage));
                }
            }
        });
    }

    /** The next page, when the user nears the end of the list. */
    public void loadMore() {
        if (nextCursor == null || isLoading() || Boolean.TRUE.equals(loadingMore.getValue())) {
            return;
        }
        int current = round;
        loadingMore.setValue(true);
        feed.getFeed(sort, query, userId, nextCursor, new ImageRepository.Callback<FeedPage>() {
            @Override
            public void onSuccess(FeedPage page) {
                if (current != round) {
                    return;
                }
                nextCursor = page.getNextCursor();
                // Images can move between pages while the user scrolls, so each is shown once
                Map<String, PublicImage> byId = new LinkedHashMap<>();
                for (PublicImage image : currentImages()) {
                    byId.put(image.getId(), image);
                }
                for (PublicImage image : page.getItems()) {
                    if (!byId.containsKey(image.getId())) {
                        byId.put(image.getId(), image);
                    }
                }
                images.setValue(new ArrayList<>(byId.values()));
                loadingMore.setValue(false);
            }

            @Override
            public void onError(String errorMessage) {
                // Scrolling again tries again
                if (current == round) {
                    loadingMore.setValue(false);
                }
            }
        });
    }

    /** After a failed refresh was reported, the images that were shown stay as they are. */
    public void errorShown() {
        state.setValue(UiState.success(null));
    }

    /** Takes out an image the user reported or that is gone. */
    public void remove(String id) {
        List<PublicImage> list = new ArrayList<>(currentImages());
        if (list.removeIf(image -> image.getId().equals(id))) {
            images.setValue(list);
        }
    }

    private boolean isLoading() {
        UiState<Void> current = state.getValue();
        return current != null && current.getStatus() == UiState.Status.LOADING;
    }

    private List<PublicImage> currentImages() {
        List<PublicImage> list = images.getValue();
        return list != null ? list : new ArrayList<>();
    }
}
