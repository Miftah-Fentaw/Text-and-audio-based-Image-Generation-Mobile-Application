package com.project.imagegeneration.data.repository;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.project.imagegeneration.R;
import com.project.imagegeneration.data.api.ApiClient;
import com.project.imagegeneration.data.api.ApiErrors;
import com.project.imagegeneration.data.api.ApiService;
import com.project.imagegeneration.data.api.Mappers;
import com.project.imagegeneration.data.local.AppPreferences;
import com.project.imagegeneration.data.model.ApiDtos;
import com.project.imagegeneration.domain.model.GenerationRequest;
import com.project.imagegeneration.domain.model.GenerationResult;
import com.project.imagegeneration.domain.model.ModelCatalog;
import com.project.imagegeneration.domain.repository.ImageRepository;
import com.project.imagegeneration.util.Constants;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Response;

/** Images from the Media Hub server. The requests are described in docs/api.md. */
public class ImageRepositoryImpl implements ImageRepository {

    private static final MediaType TEXT = MediaType.parse("text/plain");

    private final AppPreferences preferences;
    private final Gson gson = new Gson();

    public ImageRepositoryImpl(AppPreferences preferences) {
        this.preferences = preferences;
    }

    private ApiService api() {
        return ApiClient.service();
    }

    @Nullable
    private static String visibilityOf(GenerationRequest request) {
        return request.getShared() == null ? null : (request.getShared() ? "public" : "private");
    }

    @Override
    public Job generate(GenerationRequest request, Callback<GenerationResult> callback) {
        ApiDtos.GenerationRequest body = new ApiDtos.GenerationRequest(
                request.getPrompt(),
                request.getNegativePrompt(),
                request.getStyle().id,
                request.getRatio().value,
                request.getModelId(),
                visibilityOf(request),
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
        if (options.getModelId() != null) {
            fields.put("model", RequestBody.create(TEXT, options.getModelId()));
        }
        String visibility = visibilityOf(options);
        if (visibility != null) {
            fields.put("visibility", RequestBody.create(TEXT, visibility));
        }
        return new GenerationJob(callback).start(api().generateFromAudio(audio, fields));
    }

    @Override
    public void getModels(Callback<ModelCatalog> callback) {
        api().getModels().enqueue(new retrofit2.Callback<ApiDtos.Models>() {
            @Override
            public void onResponse(@NonNull Call<ApiDtos.Models> call, @NonNull Response<ApiDtos.Models> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    callback.onError(ApiErrors.describe(response));
                    return;
                }
                preferences.setModelsCache(gson.toJson(response.body()));
                callback.onSuccess(Mappers.toCatalog(response.body()));
            }

            @Override
            public void onFailure(@NonNull Call<ApiDtos.Models> call, @NonNull Throwable t) {
                callback.onError(ApiErrors.describe(t));
            }
        });
    }

    @Override
    public ModelCatalog getCachedModels() {
        String json = preferences.getModelsCache();
        try {
            return Mappers.toCatalog(json != null ? gson.fromJson(json, ApiDtos.Models.class) : null);
        } catch (JsonParseException e) {
            return Mappers.toCatalog(null);
        }
    }

    @Override
    public void checkServer(Callback<String> callback) {
        api().health("./").enqueue(new retrofit2.Callback<ApiDtos.Health>() {
            @Override
            public void onResponse(@NonNull Call<ApiDtos.Health> call, @NonNull Response<ApiDtos.Health> response) {
                if (!response.isSuccessful()) {
                    callback.onError(ApiErrors.describe(response));
                    return;
                }
                ApiDtos.Health health = response.body();
                callback.onSuccess(health != null && health.message != null
                        ? health.message : ApiErrors.text(R.string.server_answers));
            }

            @Override
            public void onFailure(@NonNull Call<ApiDtos.Health> call, @NonNull Throwable t) {
                callback.onError(ApiErrors.describe(t));
            }
        });
    }

    private static final retrofit2.Callback<ApiDtos.Generation> IGNORE = new retrofit2.Callback<ApiDtos.Generation>() {
        @Override
        public void onResponse(@NonNull Call<ApiDtos.Generation> call, @NonNull Response<ApiDtos.Generation> response) {
        }

        @Override
        public void onFailure(@NonNull Call<ApiDtos.Generation> call, @NonNull Throwable t) {
        }
    };

    /** Sends a generation request and, while the server is still working on it, polls for the result. */
    private class GenerationJob implements Job, retrofit2.Callback<ApiDtos.Generation> {

        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Callback<GenerationResult> callback;
        private Call<ApiDtos.Generation> call;
        @Nullable
        private String generationId;
        private boolean cancelled;
        private int polls;

        GenerationJob(Callback<GenerationResult> callback) {
            this.callback = callback;
        }

        GenerationJob start(Call<ApiDtos.Generation> newCall) {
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
        public void onResponse(@NonNull Call<ApiDtos.Generation> call, @NonNull Response<ApiDtos.Generation> response) {
            if (cancelled) {
                return;
            }
            ApiDtos.Generation dto = response.body();
            if (!response.isSuccessful() || dto == null) {
                callback.onError(ApiErrors.describe(response));
                return;
            }
            if (dto.id != null) {
                generationId = dto.id;
            }
            if ("failed".equals(dto.status) || "cancelled".equals(dto.status)) {
                callback.onError(dto.errorMessage != null
                        ? dto.errorMessage : ApiErrors.text(R.string.error_generation_failed));
            } else if ("completed".equals(dto.status) && dto.imageUrl != null) {
                callback.onSuccess(new GenerationResult(Mappers.toItem(dto)));
            } else if (dto.id != null && ("pending".equals(dto.status) || "processing".equals(dto.status))) {
                if (polls++ < Constants.MAX_POLLS) {
                    handler.postDelayed(() -> start(api().getGeneration(dto.id)), Constants.POLL_INTERVAL_MS);
                } else {
                    callback.onError(ApiErrors.text(R.string.error_takes_long));
                }
            } else {
                callback.onError(ApiErrors.text(R.string.error_no_image));
            }
        }

        @Override
        public void onFailure(@NonNull Call<ApiDtos.Generation> call, @NonNull Throwable t) {
            if (!cancelled) {
                callback.onError(ApiErrors.describe(t));
            }
        }
    }
}
