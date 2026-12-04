package com.project.imagegeneration.presentation.viewmodel;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.project.imagegeneration.domain.model.GenerationResult;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.model.ImageStyle;
import com.project.imagegeneration.domain.repository.ImageRepository;
import com.project.imagegeneration.domain.repository.LibraryRepository;
import com.project.imagegeneration.domain.usecase.GenerateFromAudioUseCase;
import com.project.imagegeneration.domain.usecase.GenerateFromTextUseCase;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.util.Dates;
import com.project.imagegeneration.util.ServiceLocator;

import java.io.File;
import java.util.Collections;
import java.util.UUID;

/** Shared by the whole activity, so an image keeps generating while the user looks around. */
public class ImageGenerationViewModel extends ViewModel {

    private final GenerateFromTextUseCase generateFromTextUseCase;
    private final GenerateFromAudioUseCase generateFromAudioUseCase;
    private final LibraryRepository library = ServiceLocator.library();

    private final MutableLiveData<UiState<HistoryItem>> generationState = new MutableLiveData<>(UiState.idle());

    private ImageRepository.Job job;
    private String draft = "";
    private ImageStyle style = ImageStyle.ANY;
    private boolean speaking;
    private File recording;
    private long recordingLength;

    public ImageGenerationViewModel() {
        ImageRepository repository = ServiceLocator.images();
        this.generateFromTextUseCase = new GenerateFromTextUseCase(repository);
        this.generateFromAudioUseCase = new GenerateFromAudioUseCase(repository);
    }

    public LiveData<UiState<HistoryItem>> getGenerationState() {
        return generationState;
    }

    /** The text in the prompt field, kept while the user visits other tabs. */
    public String getDraft() {
        return draft;
    }

    public void setDraft(String draft) {
        this.draft = draft;
    }

    public ImageStyle getStyle() {
        return style;
    }

    public void setStyle(ImageStyle style) {
        this.style = style;
    }

    /** Whether the create screen shows the microphone instead of the prompt field. */
    public boolean isSpeaking() {
        return speaking;
    }

    public void setSpeaking(boolean speaking) {
        this.speaking = speaking;
    }

    /** The voice prompt that has not been used yet, or null. */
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
        }
    }

    public void generateFromText() {
        generationState.setValue(UiState.loading());
        String prompt = style.applyTo(draft);
        job = generateFromTextUseCase.execute(prompt, new ResultCallback(prompt, false));
    }

    /** @param fallbackTitle used when the server does not answer with the words it heard */
    public void generateFromRecording(String fallbackTitle) {
        generationState.setValue(UiState.loading());
        job = generateFromAudioUseCase.execute(recording, new ResultCallback(fallbackTitle, true));
    }

    public void cancel() {
        if (job != null) {
            job.cancel();
            job = null;
        }
        reset();
    }

    /** Call after a result has been shown, so it is not shown again. */
    public void reset() {
        generationState.setValue(UiState.idle());
    }

    @Override
    protected void onCleared() {
        if (job != null) {
            job.cancel();
        }
        deleteRecording();
    }

    private class ResultCallback implements ImageRepository.Callback<GenerationResult> {

        private final String requestedPrompt;
        private final boolean fromVoice;

        ResultCallback(String requestedPrompt, boolean fromVoice) {
            this.requestedPrompt = requestedPrompt;
            this.fromVoice = fromVoice;
        }

        @Override
        public void onSuccess(GenerationResult result) {
            // For voice prompts the server answers with the words it heard
            HistoryItem creation = new HistoryItem(
                    result.getId() != null ? result.getId() : UUID.randomUUID().toString(),
                    result.getPrompt() != null ? result.getPrompt() : requestedPrompt,
                    result.getImageUrl(),
                    Dates.now(),
                    fromVoice);
            if (fromVoice) {
                deleteRecording();
            }
            library.saveCreations(Collections.singletonList(creation));
            generationState.setValue(UiState.success(creation));
        }

        @Override
        public void onError(String errorMessage) {
            generationState.setValue(UiState.error(errorMessage));
        }
    }
}
