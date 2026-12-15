package com.project.imagegeneration.presentation.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.repository.ImageRepository;
import com.project.imagegeneration.domain.repository.LibraryRepository;
import com.project.imagegeneration.domain.usecase.GetHistoryUseCase;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.util.ServiceLocator;

import java.util.List;

/** Shows the creations saved on the phone at once and adds the ones the server knows about. */
public class HistoryViewModel extends ViewModel {

    private final LibraryRepository library = ServiceLocator.library();
    private final GetHistoryUseCase getHistoryUseCase = new GetHistoryUseCase(ServiceLocator.images());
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

    public void refresh() {
        refreshState.setValue(UiState.loading());
        getHistoryUseCase.execute(new ImageRepository.Callback<List<HistoryItem>>() {
            @Override
            public void onSuccess(List<HistoryItem> result) {
                library.saveCreations(result);
                refreshState.setValue(UiState.success(null));
            }

            @Override
            public void onError(String errorMessage) {
                refreshState.setValue(UiState.error(errorMessage));
            }
        });
    }
}
