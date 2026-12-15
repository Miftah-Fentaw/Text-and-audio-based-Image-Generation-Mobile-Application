package com.project.imagegeneration.presentation.viewmodel;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.SystemClock;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.project.imagegeneration.MediaHubApp;
import com.project.imagegeneration.R;
import com.project.imagegeneration.data.local.AppPreferences;
import com.project.imagegeneration.data.media.ImageFiles;
import com.project.imagegeneration.domain.model.AspectRatio;
import com.project.imagegeneration.domain.model.GenerationRequest;
import com.project.imagegeneration.domain.model.GenerationResult;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.model.ImageStyle;
import com.project.imagegeneration.domain.repository.ImageRepository;
import com.project.imagegeneration.domain.repository.LibraryRepository;
import com.project.imagegeneration.domain.usecase.GenerateFromAudioUseCase;
import com.project.imagegeneration.domain.usecase.GenerateFromTextUseCase;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.presentation.view.Notifications;
import com.project.imagegeneration.util.Dates;
import com.project.imagegeneration.util.ServiceLocator;

import java.io.File;
import java.util.Collections;
import java.util.UUID;

/**
 * Shared by the whole activity, so an image keeps generating, and the prompt stays, while the user
 * looks around.
 */
public class ImageGenerationViewModel extends ViewModel {

    private final Context context = ServiceLocator.context();
    private final AppPreferences preferences = ServiceLocator.preferences();
    private final LibraryRepository library = ServiceLocator.library();
    private final GenerateFromTextUseCase generateFromText;
    private final GenerateFromAudioUseCase generateFromAudio;

    private final MutableLiveData<UiState<HistoryItem>> state = new MutableLiveData<>(UiState.idle());

    private ImageRepository.Job job;
    @Nullable
    private GenerationRequest running;
    private long startedAt;

    private String draft = "";
    private boolean draftFromVoice;
    private ImageStyle style;
    private AspectRatio ratio;
    private String negativePrompt = "";
    @Nullable
    private File recording;
    private long recordingLength;

    public ImageGenerationViewModel() {
        ImageRepository repository = ServiceLocator.images();
        generateFromText = new GenerateFromTextUseCase(repository, context.getString(R.string.error_prompt_empty));
        generateFromAudio = new GenerateFromAudioUseCase(repository, context.getString(R.string.error_recording_gone));
        style = preferences.getDefaultStyle();
        ratio = preferences.getDefaultRatio();
    }

    public LiveData<UiState<HistoryItem>> getState() {
        return state;
    }

    public boolean isGenerating() {
        return state.getValue() != null && state.getValue().getStatus() == UiState.Status.LOADING;
    }

    /** What is being made right now, or null. */
    @Nullable
    public GenerationRequest getRunning() {
        return isGenerating() ? running : null;
    }

    /** When the running image was started, in {@link SystemClock#elapsedRealtime()}. */
    public long getStartedAt() {
        return startedAt;
    }

    // The prompt that is being written

    public String getDraft() {
        return draft;
    }

    /** @param fromVoice whether the words came from speech */
    public void setDraft(String draft, boolean fromVoice) {
        this.draft = draft;
        this.draftFromVoice = fromVoice && !draft.trim().isEmpty();
    }

    /** Typing keeps the voice mark only while some words are left. */
    public void editDraft(String text) {
        draft = text;
        if (text.trim().isEmpty()) {
            draftFromVoice = false;
        }
    }

    public boolean isDraftFromVoice() {
        return draftFromVoice;
    }

    public ImageStyle getStyle() {
        return style;
    }

    public void setStyle(ImageStyle style) {
        this.style = style;
    }

    public AspectRatio getRatio() {
        return ratio;
    }

    public void setRatio(AspectRatio ratio) {
        this.ratio = ratio;
    }

    public String getNegativePrompt() {
        return negativePrompt;
    }

    public void setNegativePrompt(String negativePrompt) {
        this.negativePrompt = negativePrompt;
    }

    // A recording for the server, when speech cannot become text on the phone

    @Nullable
    public File getRecording() {
        return recording;
    }

    public long getRecordingLength() {
        return recordingLength;
    }

    public void setRecording(File recording, long length) {
        deleteRecording();
        this.recording = recording;
        this.recordingLength = length;
    }

    public void deleteRecording() {
        if (recording != null) {
            recording.delete();
            recording = null;
            recordingLength = 0;
        }
    }

    // Making images

    public void generate() {
        start(new GenerationRequest(draft, style, ratio, negativePrompt, draftFromVoice), null);
    }

    /** Makes another image with the settings of an earlier one. */
    public void generateAgain(GenerationRequest request) {
        draft = request.getPrompt();
        draftFromVoice = request.isFromVoice();
        style = request.getStyle();
        ratio = request.getRatio();
        negativePrompt = request.getNegativePrompt() != null ? request.getNegativePrompt() : "";
        start(request, null);
    }

    public void generateFromRecording() {
        GenerationRequest options = new GenerationRequest(
                context.getString(R.string.voice_image), style, ratio, negativePrompt, true);
        start(options, recording);
    }

    private void start(GenerationRequest request, @Nullable File audio) {
        if (isGenerating()) {
            return;
        }
        running = request;
        startedAt = SystemClock.elapsedRealtime();
        Notifications.cancel(context);
        state.setValue(UiState.loading());
        ResultCallback callback = new ResultCallback(request, audio != null);
        job = audio != null
                ? generateFromAudio.execute(audio, request, callback)
                : generateFromText.execute(request, callback);
    }

    /** Stops waiting. The server is asked to stop too. */
    public void cancel() {
        if (job != null) {
            job.cancel();
            job = null;
        }
        reset();
    }

    /** Call after a result has been shown, so it is not shown again. */
    public void reset() {
        state.setValue(UiState.idle());
    }

    @Override
    protected void onCleared() {
        if (job != null) {
            job.cancel();
        }
        deleteRecording();
    }

    private void afterSuccess(HistoryItem creation) {
        if (preferences.isAutoSave() && canSaveToPhotos()) {
            ImageFiles.saveToPhotos(context, creation.getImageUrl(), success -> { });
        }
        if (!MediaHubApp.isInForeground() && preferences.isNotifyEnabled()) {
            Notifications.showReady(context, creation);
        }
    }

    /** Android 9 and older need a permission to add to the photos, which is asked for in Settings. */
    private boolean canSaveToPhotos() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                || ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    private class ResultCallback implements ImageRepository.Callback<GenerationResult> {

        private final GenerationRequest request;
        private final boolean fromRecording;

        ResultCallback(GenerationRequest request, boolean fromRecording) {
            this.request = request;
            this.fromRecording = fromRecording;
        }

        @Override
        public void onSuccess(GenerationResult result) {
            job = null;
            // For recordings the server answers with the words it heard
            HistoryItem creation = new HistoryItem(
                    result.getId() != null ? result.getId() : UUID.randomUUID().toString(),
                    result.getPrompt() != null ? result.getPrompt() : request.getFullPrompt(),
                    result.getImageUrl(),
                    result.getCreatedAt() != null ? result.getCreatedAt() : Dates.now(),
                    request.isFromVoice(),
                    request.getStyle().id,
                    request.getRatio().value,
                    request.getNegativePrompt());
            if (fromRecording) {
                deleteRecording();
            }
            library.saveCreations(Collections.singletonList(creation));
            afterSuccess(creation);
            state.setValue(UiState.success(creation));
        }

        @Override
        public void onError(String errorMessage) {
            job = null;
            if (!MediaHubApp.isInForeground() && preferences.isNotifyEnabled()) {
                Notifications.showFailed(context, errorMessage);
            }
            state.setValue(UiState.error(errorMessage));
        }
    }
}
