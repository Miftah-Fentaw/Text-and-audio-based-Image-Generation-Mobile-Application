package com.project.imagegeneration.data.repository;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.project.imagegeneration.data.api.ApiService;
import com.project.imagegeneration.data.model.GenerationResponseDto;
import com.project.imagegeneration.data.model.HistoryResponseDto;
import com.project.imagegeneration.data.model.TextPromptDto;
import com.project.imagegeneration.domain.model.GenerationResult;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.repository.ImageRepository;
import com.project.imagegeneration.util.Constants;

import java.io.File;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Response;

public class ImageRepositoryImpl implements ImageRepository {

    private final ApiService apiService;

    public ImageRepositoryImpl(ApiService apiService) {
        this.apiService = apiService;
    }

    @Override
    public Job generateFromText(String prompt, Callback<GenerationResult> callback) {
        return new GenerationJob(callback).start(apiService.generateFromText(new TextPromptDto(prompt)));
    }

    @Override
    public Job generateFromAudio(File audioFile, Callback<GenerationResult> callback) {
        RequestBody file = RequestBody.create(MediaType.parse("audio/mp4"), audioFile);
        MultipartBody.Part body = MultipartBody.Part.createFormData("audio_file", audioFile.getName(), file);
        return new GenerationJob(callback).start(apiService.generateFromAudio(body));
    }

    @Override
    public void getHistory(Callback<List<HistoryItem>> callback) {
        apiService.getHistory().enqueue(new retrofit2.Callback<HistoryResponseDto>() {
            @Override
            public void onResponse(@NonNull Call<HistoryResponseDto> call, @NonNull Response<HistoryResponseDto> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    callback.onError(describe(response));
                    return;
                }
                List<HistoryItem> items = new ArrayList<>();
                if (response.body().getItems() != null) {
                    for (GenerationResponseDto dto : response.body().getItems()) {
                        // Generations that are unfinished or failed have no image to show
                        if (dto.getId() != null && dto.getImageUrl() != null) {
                            items.add(new HistoryItem(
                                    dto.getId(), dto.getPromptText(), dto.getImageUrl(), dto.getCreatedAt(),
                                    "audio".equals(dto.getInputType())));
                        }
                    }
                }
                callback.onSuccess(items);
            }

            @Override
            public void onFailure(@NonNull Call<HistoryResponseDto> call, @NonNull Throwable t) {
                callback.onError(describe(t));
            }
        });
    }

    /** Sends a generation request and, while the server is still working on it, polls for the result. */
    private class GenerationJob implements Job, retrofit2.Callback<GenerationResponseDto> {

        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Callback<GenerationResult> callback;
        private Call<GenerationResponseDto> call;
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
        }

        @Override
        public void onResponse(@NonNull Call<GenerationResponseDto> call, @NonNull Response<GenerationResponseDto> response) {
            if (cancelled) {
                return;
            }
            GenerationResponseDto dto = response.body();
            if (!response.isSuccessful() || dto == null) {
                callback.onError(describe(response));
            } else if ("failed".equals(dto.getStatus())) {
                callback.onError(dto.getErrorMessage() != null
                        ? dto.getErrorMessage() : "The image couldn’t be created. Try a different description.");
            } else if (dto.getImageUrl() != null) {
                callback.onSuccess(new GenerationResult(
                        dto.getId(), dto.getPromptText(), dto.getImageUrl(), dto.getStatus(), dto.getErrorMessage()));
            } else if (dto.getId() != null && isInProgress(dto.getStatus())) {
                if (polls++ < Constants.MAX_POLLS) {
                    handler.postDelayed(() -> start(apiService.getGeneration(dto.getId())), Constants.POLL_INTERVAL_MS);
                } else {
                    callback.onError("This is taking longer than usual. Check your Gallery in a few minutes.");
                }
            } else {
                callback.onError("The server didn’t return an image. Try again.");
            }
        }

        @Override
        public void onFailure(@NonNull Call<GenerationResponseDto> call, @NonNull Throwable t) {
            if (!cancelled) {
                callback.onError(describe(t));
            }
        }

        private boolean isInProgress(String status) {
            return "pending".equals(status) || "processing".equals(status);
        }
    }

    private static String describe(Throwable t) {
        if (t instanceof SocketTimeoutException) {
            return "The server took too long to answer. Try again.";
        }
        if (t instanceof IOException) {
            return "Can’t reach the server. Check your connection and try again.";
        }
        return "The server sent an unexpected answer. Try again.";
    }

    private static String describe(Response<?> response) {
        if (response.code() == 404) {
            return "This isn’t available on the server yet.";
        }
        String detail = readDetail(response.errorBody());
        return detail != null ? detail : "The server had a problem (error " + response.code() + "). Try again.";
    }

    /** FastAPI puts a readable message in "detail" when an endpoint raises an HTTPException. */
    private static String readDetail(ResponseBody body) {
        if (body == null) {
            return null;
        }
        try {
            JsonElement json = JsonParser.parseString(body.string());
            JsonElement detail = json.isJsonObject() ? json.getAsJsonObject().get("detail") : null;
            return detail != null && detail.isJsonPrimitive() ? detail.getAsString() : null;
        } catch (IOException | JsonParseException e) {
            return null;
        }
    }
}
