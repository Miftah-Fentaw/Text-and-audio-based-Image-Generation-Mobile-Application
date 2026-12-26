package media.mint.app.presentation.viewmodel;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import media.mint.app.data.local.AppPreferences;
import media.mint.app.domain.model.Activity;
import media.mint.app.domain.model.ActivityPage;
import media.mint.app.domain.model.User;
import media.mint.app.domain.repository.FeedRepository;
import media.mint.app.domain.repository.ImageRepository;
import media.mint.app.presentation.state.UiState;
import media.mint.app.util.ServiceLocator;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Hearts other people gave the user's images, a page at a time. Remembers when the user last
 * looked, so the hearts since then can be marked new.
 */
public class ActivityViewModel extends ViewModel {

    private final FeedRepository feed = ServiceLocator.feed();
    private final AppPreferences preferences = ServiceLocator.preferences();
    private final MutableLiveData<List<Activity>> items = new MutableLiveData<>(new ArrayList<>());
    /** The first page: loading, failed or loaded */
    private final MutableLiveData<UiState<Void>> state = new MutableLiveData<>(UiState.idle());
    private final String userId;
    /** When the user looked before this visit, in milliseconds since 1970, or 0 the first time */
    private final long seenBefore;
    @Nullable
    private String nextCursor;
    private boolean loaded;
    private boolean loadingMore;
    /** Counts requests, so late answers to older ones are ignored */
    private int round;

    public ActivityViewModel() {
        User user = ServiceLocator.auth().getCurrentUser();
        userId = user != null ? user.getId() : "";
        seenBefore = preferences.getActivitySeenAt(userId);
    }

    public LiveData<List<Activity>> getItems() {
        return items;
    }

    public LiveData<UiState<Void>> getState() {
        return state;
    }

    public long getSeenBefore() {
        return seenBefore;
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
        loadingMore = false;
        state.setValue(UiState.loading());
        feed.getActivity(null, new ImageRepository.Callback<ActivityPage>() {
            @Override
            public void onSuccess(ActivityPage page) {
                if (current != round) {
                    return;
                }
                loaded = true;
                nextCursor = page.getNextCursor();
                items.setValue(page.getItems());
                state.setValue(UiState.success(null));
                preferences.setActivitySeenAt(userId, System.currentTimeMillis());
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
        if (nextCursor == null || isLoading() || loadingMore) {
            return;
        }
        int current = round;
        loadingMore = true;
        feed.getActivity(nextCursor, new ImageRepository.Callback<ActivityPage>() {
            @Override
            public void onSuccess(ActivityPage page) {
                if (current != round) {
                    return;
                }
                loadingMore = false;
                nextCursor = page.getNextCursor();
                Map<String, Activity> byKey = new LinkedHashMap<>();
                List<Activity> shown = items.getValue();
                for (Activity activity : shown != null ? shown : new ArrayList<Activity>()) {
                    byKey.put(activity.getKey(), activity);
                }
                for (Activity activity : page.getItems()) {
                    if (!byKey.containsKey(activity.getKey())) {
                        byKey.put(activity.getKey(), activity);
                    }
                }
                items.setValue(new ArrayList<>(byKey.values()));
            }

            @Override
            public void onError(String errorMessage) {
                // Scrolling again tries again
                if (current == round) {
                    loadingMore = false;
                }
            }
        });
    }

    /** After a failed refresh was reported, the hearts that were shown stay as they are. */
    public void errorShown() {
        state.setValue(UiState.success(null));
    }

    private boolean isLoading() {
        UiState<Void> current = state.getValue();
        return current != null && current.getStatus() == UiState.Status.LOADING;
    }
}
