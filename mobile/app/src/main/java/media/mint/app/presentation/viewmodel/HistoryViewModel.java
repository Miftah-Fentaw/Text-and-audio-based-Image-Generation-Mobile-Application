package media.mint.app.presentation.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import media.mint.app.domain.model.HistoryItem;
import media.mint.app.domain.repository.LibraryRepository;
import media.mint.app.presentation.state.UiState;
import media.mint.app.util.ServiceLocator;

import java.util.List;

/** Shows the copy of the library on the phone at once, then brings it up to date from the server. */
public class HistoryViewModel extends ViewModel {

    private final LibraryRepository library = ServiceLocator.library();
    private final MutableLiveData<UiState<Void>> refreshState = new MutableLiveData<>(UiState.idle());
    /** What the gallery shows, kept while the screen turns. */
    private int filter = -1;
    private String query = "";
    private boolean searching;

    public LiveData<List<HistoryItem>> getCreations() {
        return library.getCreations();
    }

    public LiveData<UiState<Void>> getRefreshState() {
        return refreshState;
    }

    /** -1 until the screen picks one. */
    public int getFilter() {
        return filter;
    }

    public void setFilter(int filter) {
        this.filter = filter;
    }

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query;
    }

    public boolean isSearching() {
        return searching;
    }

    public void setSearching(boolean searching) {
        this.searching = searching;
    }

    /** The connection is back: loads what couldn't be loaded without it. */
    public void reloadIfFailed() {
        UiState<Void> current = refreshState.getValue();
        if (current != null && current.getStatus() == UiState.Status.ERROR) {
            refresh();
        }
    }

    public void refresh() {
        refreshState.setValue(UiState.loading());
        library.sync(new LibraryRepository.Result() {
            @Override
            public void onSuccess() {
                refreshState.setValue(UiState.success(null));
            }

            @Override
            public void onError(String errorMessage) {
                refreshState.setValue(UiState.error(errorMessage));
            }
        });
    }
}
