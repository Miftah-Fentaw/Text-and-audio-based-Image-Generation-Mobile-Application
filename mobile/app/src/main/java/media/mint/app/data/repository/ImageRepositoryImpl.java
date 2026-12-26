package media.mint.app.data.repository;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import media.mint.app.R;
import media.mint.app.data.api.ApiClient;
import media.mint.app.data.api.ApiErrors;
import media.mint.app.data.api.ApiService;
import media.mint.app.data.api.Mappers;
import media.mint.app.data.api.SessionException;
import media.mint.app.data.local.AppPreferences;
import media.mint.app.data.model.ApiDtos;
import media.mint.app.domain.model.GenerationRequest;
import media.mint.app.domain.model.GenerationResult;
import media.mint.app.domain.model.ModelCatalog;
import media.mint.app.domain.repository.ImageRepository;
import media.mint.app.util.Constants;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Response;

/** Images from the Mint server. The requests are described in docs/api.md. */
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
                request.getStyle().getId(),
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
        fields.put("style", RequestBody.create(TEXT, options.getStyle().getId()));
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
        /** Questions in a row that got no answer */
        private int misses;
        private long followedSince;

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
                if (generationId != null && isPassing(response.code())) {
                    misses++;
                    askAgain();
                } else {
                    callback.onError(ApiErrors.describe(response));
                }
                return;
            }
            misses = 0;
            if (dto.id != null && generationId == null) {
                generationId = dto.id;
                followedSince = SystemClock.elapsedRealtime();
            }
            if ("failed".equals(dto.status) || "cancelled".equals(dto.status)) {
                callback.onError(dto.errorMessage != null
                        ? dto.errorMessage : ApiErrors.text(R.string.error_generation_failed));
            } else if ("completed".equals(dto.status) && dto.imageUrl != null) {
                callback.onSuccess(new GenerationResult(Mappers.toItem(dto)));
            } else if (dto.id != null && ("pending".equals(dto.status) || "processing".equals(dto.status))) {
                askAgain();
            } else {
                callback.onError(ApiErrors.text(R.string.error_no_image));
            }
        }

        @Override
        public void onFailure(@NonNull Call<ApiDtos.Generation> call, @NonNull Throwable t) {
            if (cancelled) {
                return;
            }
            boolean ended = t instanceof SessionException && ((SessionException) t).isEnded();
            if (generationId != null && t instanceof IOException && !ended) {
                // The server goes on making the image without us, so a drop doesn't lose it
                misses++;
                askAgain();
            } else {
                callback.onError(ApiErrors.describe(t));
            }
        }

        /** Asks about the image again in a moment, later each time there is no answer. */
        private void askAgain() {
            boolean tooLong = SystemClock.elapsedRealtime() - followedSince > Constants.FOLLOW_LIMIT_MS;
            if (polls++ >= Constants.MAX_POLLS || tooLong) {
                callback.onError(ApiErrors.text(misses > 0 ? R.string.error_image_lost : R.string.error_takes_long));
                return;
            }
            long wait = Math.min(Constants.POLL_INTERVAL_MS * (misses + 1), Constants.LONGEST_POLL_INTERVAL_MS);
            handler.postDelayed(() -> start(api().getGeneration(generationId)), wait);
        }

        private boolean isPassing(int code) {
            return code >= 500 || code == 429 || code == 408;
        }
    }
}
