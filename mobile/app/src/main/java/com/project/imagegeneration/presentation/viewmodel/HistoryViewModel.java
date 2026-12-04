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

    public LiveData<List<HistoryItem>> getCreations() {
        return library.getCreations();
    }

    public LiveData<UiState<Void>> getRefreshState() {
        return refreshState;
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
