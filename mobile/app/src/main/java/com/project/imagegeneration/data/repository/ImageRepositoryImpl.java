package com.project.imagegeneration.data.repository;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project.imagegeneration.R;
import com.project.imagegeneration.data.api.ApiClient;
import com.project.imagegeneration.data.api.ApiErrors;
import com.project.imagegeneration.data.api.ApiService;
import com.project.imagegeneration.data.model.GenerationRequestDto;
import com.project.imagegeneration.data.model.GenerationResponseDto;
import com.project.imagegeneration.data.model.HealthDto;
import com.project.imagegeneration.data.model.HistoryResponseDto;
import com.project.imagegeneration.domain.model.GenerationRequest;
import com.project.imagegeneration.domain.model.GenerationResult;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.repository.ImageRepository;
import com.project.imagegeneration.util.Constants;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Response;

/** Images from the FastAPI backend. The requests are described in docs/api.md. */
public class ImageRepositoryImpl implements ImageRepository {

    private static final MediaType TEXT = MediaType.parse("text/plain");

    private ApiService api() {
        return ApiClient.service();
    }

    @Override
    public Job generate(GenerationRequest request, Callback<GenerationResult> callback) {
        GenerationRequestDto body = new GenerationRequestDto(
                request.getFullPrompt(),
                request.getNegativePrompt(),
                request.getStyle().id,
                request.getRatio().value,
                request.isFromVoice() ? "audio" : "text");
        return new GenerationJob(callback).start(api().generate(body));
    }

    @Override
    public Job generateFromAudio(File audioFile, GenerationRequest options, Callback<GenerationResult> callback) {
        RequestBody file = RequestBody.create(MediaType.parse("audio/mp4"), audioFile);
        MultipartBody.Part audio = MultipartBody.Part.createFormData("audio_file", audioFile.getName(), file);
        Map<String, RequestBody> fields = new HashMap<>();
        fields.put("style", RequestBody.create(TEXT, options.getStyle().id));
        fields.put("aspect_ratio", RequestBody.create(TEXT, options.getRatio().value));
        if (options.getNegativePrompt() != null) {
            fields.put("negative_prompt", RequestBody.create(TEXT, options.getNegativePrompt()));
        }
        return new GenerationJob(callback).start(api().generateFromAudio(audio, fields));
    }

    @Override
    public void getHistory(Callback<List<HistoryItem>> callback) {
        api().getHistory().enqueue(new retrofit2.Callback<HistoryResponseDto>() {
            @Override
            public void onResponse(@NonNull Call<HistoryResponseDto> call, @NonNull Response<HistoryResponseDto> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    callback.onError(ApiErrors.describe(response));
                    return;
                }
                List<HistoryItem> items = new ArrayList<>();
                if (response.body().getItems() != null) {
                    for (GenerationResponseDto dto : response.body().getItems()) {
                        // Generations that are unfinished or failed have no image to show
                        if (dto != null && dto.getId() != null && dto.getImageUrl() != null) {
                            items.add(toItem(dto));
                        }
                    }
                }
                callback.onSuccess(items);
            }

            @Override
            public void onFailure(@NonNull Call<HistoryResponseDto> call, @NonNull Throwable t) {
                callback.onError(ApiErrors.describe(t));
            }
        });
    }

    @Override
    public void deleteGeneration(String id) {
        api().deleteGeneration(id).enqueue(IGNORE);
    }

    @Override
    public void checkServer(Callback<String> callback) {
        api().health("./").enqueue(new retrofit2.Callback<HealthDto>() {
            @Override
            public void onResponse(@NonNull Call<HealthDto> call, @NonNull Response<HealthDto> response) {
                if (!response.isSuccessful()) {
                    callback.onError(ApiErrors.describe(response));
                    return;
                }
                HealthDto health = response.body();
                callback.onSuccess(health != null && health.message != null
                        ? health.message : ApiErrors.text(R.string.server_answers));
            }

            @Override
            public void onFailure(@NonNull Call<HealthDto> call, @NonNull Throwable t) {
                callback.onError(ApiErrors.describe(t));
            }
        });
    }

    private static HistoryItem toItem(GenerationResponseDto dto) {
        return new HistoryItem(dto.getId(), dto.getPromptText(), dto.getImageUrl(), dto.getCreatedAt(),
                "audio".equals(dto.getInputType()), dto.getStyle(), dto.getAspectRatio(), dto.getNegativePrompt());
    }

    private static final retrofit2.Callback<Void> IGNORE = new retrofit2.Callback<Void>() {
        @Override
        public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
        }

        @Override
        public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
        }
    };

    /** Sends a generation request and, while the server is still working on it, polls for the result. */
    private class GenerationJob implements Job, retrofit2.Callback<GenerationResponseDto> {

        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Callback<GenerationResult> callback;
        private Call<GenerationResponseDto> call;
        @Nullable
        private String generationId;
        private boolean cancelled;
        private int polls;

        GenerationJob(Callback<GenerationResult> callback) {
            this.callback = callback;
        }

        GenerationJob start(Call<GenerationResponseDto> newCall) {
            call = newCall;
            call.enqueue(this);
            return this;
        }

        @Override
        public void cancel() {
            cancelled = true;
            handler.removeCallbacksAndMessages(null);
            call.cancel();
            if (generationId != null) {
                api().cancelGeneration(generationId).enqueue(IGNORE);
            }
        }

        @Override
        public void onResponse(@NonNull Call<GenerationResponseDto> call, @NonNull Response<GenerationResponseDto> response) {
            if (cancelled) {
                return;
            }
            GenerationResponseDto dto = response.body();
            if (!response.isSuccessful() || dto == null) {
                callback.onError(ApiErrors.describe(response));
                return;
            }
            if (dto.getId() != null) {
                generationId = dto.getId();
            }
            if ("failed".equals(dto.getStatus())) {
                callback.onError(dto.getErrorMessage() != null
                        ? dto.getErrorMessage() : ApiErrors.text(R.string.error_generation_failed));
            } else if (dto.getImageUrl() != null) {
                callback.onSuccess(new GenerationResult(
                        dto.getId(), dto.getPromptText(), dto.getImageUrl(), dto.getCreatedAt()));
            } else if (dto.getId() != null && isInProgress(dto.getStatus())) {
                if (polls++ < Constants.MAX_POLLS) {
                    handler.postDelayed(() -> start(api().getGeneration(dto.getId())), Constants.POLL_INTERVAL_MS);
                } else {
                    callback.onError(ApiErrors.text(R.string.error_takes_long));
                }
            } else {
                callback.onError(ApiErrors.text(R.string.error_no_image));
            }
        }

        @Override
        public void onFailure(@NonNull Call<GenerationResponseDto> call, @NonNull Throwable t) {
            if (!cancelled) {
                callback.onError(ApiErrors.describe(t));
            }
        }

        private boolean isInProgress(String status) {
            return "pending".equals(status) || "processing".equals(status);
        }
    }
}
