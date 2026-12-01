package com.project.imagegeneration.presentation.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.project.imagegeneration.data.api.ApiClient;
import com.project.imagegeneration.data.repository.ImageRepositoryImpl;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.repository.ImageRepository;
import com.project.imagegeneration.domain.usecase.GetHistoryUseCase;
import com.project.imagegeneration.presentation.state.UiState;

import java.util.List;

public class HistoryViewModel extends ViewModel {

    private final GetHistoryUseCase getHistoryUseCase;
    private final MutableLiveData<UiState<List<HistoryItem>>> historyState = new MutableLiveData<>(UiState.idle());

    public HistoryViewModel() {
        ImageRepository repository = new ImageRepositoryImpl(ApiClient.getApiService());
        this.getHistoryUseCase = new GetHistoryUseCase(repository);
    }

    public LiveData<UiState<List<HistoryItem>>> getHistoryState() {
        return historyState;
    }

    public void loadHistory() {
        historyState.setValue(UiState.loading());
        getHistoryUseCase.execute(new ImageRepository.Callback<List<HistoryItem>>() {
            @Override
            public void onSuccess(List<HistoryItem> result) {
                historyState.postValue(UiState.success(result));
            }

            @Override
            public void onError(String errorMessage) {
                historyState.postValue(UiState.error(errorMessage));
            }
        });
    }
}
