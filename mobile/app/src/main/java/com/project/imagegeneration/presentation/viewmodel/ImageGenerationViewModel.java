package com.project.imagegeneration.presentation.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.project.imagegeneration.data.api.ApiClient;
import com.project.imagegeneration.data.repository.ImageRepositoryImpl;
import com.project.imagegeneration.domain.model.GenerationResult;
import com.project.imagegeneration.domain.repository.ImageRepository;
import com.project.imagegeneration.domain.usecase.GenerateFromAudioUseCase;
import com.project.imagegeneration.domain.usecase.GenerateFromTextUseCase;
import com.project.imagegeneration.presentation.state.UiState;

import java.io.File;

public class ImageGenerationViewModel extends ViewModel {

    private final GenerateFromTextUseCase generateFromTextUseCase;
    private final GenerateFromAudioUseCase generateFromAudioUseCase;

    private final MutableLiveData<UiState<GenerationResult>> generationState = new MutableLiveData<>(UiState.idle());

    public ImageGenerationViewModel() {
        ImageRepository repository = new ImageRepositoryImpl(ApiClient.getApiService());
        this.generateFromTextUseCase = new GenerateFromTextUseCase(repository);
        this.generateFromAudioUseCase = new GenerateFromAudioUseCase(repository);
    }

    public ImageGenerationViewModel(GenerateFromTextUseCase generateFromTextUseCase, GenerateFromAudioUseCase generateFromAudioUseCase) {
        this.generateFromTextUseCase = generateFromTextUseCase;
        this.generateFromAudioUseCase = generateFromAudioUseCase;
    }

    public LiveData<UiState<GenerationResult>> getGenerationState() {
        return generationState;
    }

    public void generateFromText(String prompt) {
        generationState.setValue(UiState.loading());
        generateFromTextUseCase.execute(prompt, new ImageRepository.Callback<GenerationResult>() {
            @Override
            public void onSuccess(GenerationResult result) {
                generationState.postValue(UiState.success(result));
            }

            @Override
            public void onError(String errorMessage) {
                generationState.postValue(UiState.error(errorMessage));
            }
        });
    }

    public void generateFromAudio(File audioFile) {
        generationState.setValue(UiState.loading());
        generateFromAudioUseCase.execute(audioFile, new ImageRepository.Callback<GenerationResult>() {
            @Override
            public void onSuccess(GenerationResult result) {
                generationState.postValue(UiState.success(result));
            }

            @Override
            public void onError(String errorMessage) {
                generationState.postValue(UiState.error(errorMessage));
            }
        });
    }
}
