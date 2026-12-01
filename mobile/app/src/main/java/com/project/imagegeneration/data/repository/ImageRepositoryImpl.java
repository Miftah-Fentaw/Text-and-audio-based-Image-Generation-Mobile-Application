package com.project.imagegeneration.data.repository;

import com.project.imagegeneration.data.api.ApiService;
import com.project.imagegeneration.data.model.GenerationResponseDto;
import com.project.imagegeneration.data.model.HistoryResponseDto;
import com.project.imagegeneration.data.model.TextPromptDto;
import com.project.imagegeneration.domain.model.GenerationResult;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.repository.ImageRepository;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ImageRepositoryImpl implements ImageRepository {

    private final ApiService apiService;

    public ImageRepositoryImpl(ApiService apiService) {
        this.apiService = apiService;
    }

    @Override
    public void generateFromText(String prompt, ImageRepository.Callback<GenerationResult> callback) {
        TextPromptDto request = new TextPromptDto(prompt);
        apiService.generateFromText(request).enqueue(new Callback<GenerationResponseDto>() {
            @Override
            public void onResponse(Call<GenerationResponseDto> call, Response<GenerationResponseDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    GenerationResponseDto dto = response.body();
                    GenerationResult result = new GenerationResult(
                            dto.getId(), dto.getPromptText(), dto.getImageUrl(), dto.getStatus(), dto.getErrorMessage()
                    );
                    callback.onSuccess(result);
                } else {
                    callback.onError("Failed to generate image from text (HTTP " + response.code() + ")");
                }
            }

            @Override
            public void onFailure(Call<GenerationResponseDto> call, Throwable t) {
                callback.onError(t.getLocalizedMessage() != null ? t.getLocalizedMessage() : "Network error");
            }
        });
    }

    @Override
    public void generateFromAudio(File audioFile, ImageRepository.Callback<GenerationResult> callback) {
        RequestBody requestFile = RequestBody.create(MediaType.parse("audio/*"), audioFile);
        MultipartBody.Part body = MultipartBody.Part.createFormData("audio_file", audioFile.getName(), requestFile);

        apiService.generateFromAudio(body).enqueue(new Callback<GenerationResponseDto>() {
            @Override
            public void onResponse(Call<GenerationResponseDto> call, Response<GenerationResponseDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    GenerationResponseDto dto = response.body();
                    GenerationResult result = new GenerationResult(
                            dto.getId(), dto.getPromptText(), dto.getImageUrl(), dto.getStatus(), dto.getErrorMessage()
                    );
                    callback.onSuccess(result);
                } else {
                    callback.onError("Failed to generate image from audio (HTTP " + response.code() + ")");
                }
            }

            @Override
            public void onFailure(Call<GenerationResponseDto> call, Throwable t) {
                callback.onError(t.getLocalizedMessage() != null ? t.getLocalizedMessage() : "Network error");
            }
        });
    }

    @Override
    public void getHistory(ImageRepository.Callback<List<HistoryItem>> callback) {
        apiService.getHistory().enqueue(new Callback<HistoryResponseDto>() {
            @Override
            public void onResponse(Call<HistoryResponseDto> call, Response<HistoryResponseDto> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<HistoryItem> items = new ArrayList<>();
                    if (response.body().getItems() != null) {
                        for (GenerationResponseDto dto : response.body().getItems()) {
                            items.add(new HistoryItem(
                                    dto.getId(), dto.getPromptText(), dto.getImageUrl(), dto.getCreatedAt()
                            ));
                        }
                    }
                    callback.onSuccess(items);
                } else {
                    callback.onError("Failed to fetch history");
                }
            }

            @Override
            public void onFailure(Call<HistoryResponseDto> call, Throwable t) {
                callback.onError(t.getLocalizedMessage() != null ? t.getLocalizedMessage() : "Network error");
            }
        });
    }
}
