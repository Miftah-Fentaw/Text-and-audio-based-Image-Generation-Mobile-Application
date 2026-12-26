package media.mint.app.presentation.viewmodel;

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

import media.mint.app.MintApp;
import media.mint.app.R;
import media.mint.app.data.local.AppPreferences;
import media.mint.app.data.media.ImageFiles;
import media.mint.app.domain.model.AiModel;
import media.mint.app.domain.model.AspectRatio;
import media.mint.app.domain.model.GenerationRequest;
import media.mint.app.domain.model.GenerationResult;
import media.mint.app.domain.model.HistoryItem;
import media.mint.app.domain.model.ImageStyle;
import media.mint.app.domain.model.ModelCatalog;
import media.mint.app.domain.model.User;
import media.mint.app.domain.repository.ImageRepository;
import media.mint.app.domain.repository.LibraryRepository;
import media.mint.app.domain.usecase.GenerateFromAudioUseCase;
import media.mint.app.domain.usecase.GenerateFromTextUseCase;
import media.mint.app.presentation.state.UiState;
import media.mint.app.presentation.view.Notifications;
import media.mint.app.util.ServiceLocator;

import java.io.File;
import java.util.Collections;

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

    private final ImageRepository images = ServiceLocator.images();
    private final MutableLiveData<UiState<HistoryItem>> state = new MutableLiveData<>(UiState.idle());
    private final MutableLiveData<ModelCatalog> models = new MutableLiveData<>();
    /** Null until the server has offered a model */
    private final MutableLiveData<AiModel> chosenModel = new MutableLiveData<>();
    private final MutableLiveData<UiState<Void>> modelsState = new MutableLiveData<>(UiState.idle());

    private ImageRepository.Job job;
    @Nullable
    private GenerationRequest running;
    private long startedAt;

    private String draft = "";
    private boolean draftFromVoice;
    private ImageStyle style;
    private AspectRatio ratio;
    private String negativePrompt = "";
    /** The model the user picked, or null for the server's default */
    @Nullable
    private String modelId;
    /** Null follows the user's setting for new images */
    @Nullable
    private Boolean shared;
    @Nullable
    private File recording;
    private long recordingLength;

    public ImageGenerationViewModel() {
        generateFromText = new GenerateFromTextUseCase(images, context.getString(R.string.error_prompt_empty));
        generateFromAudio = new GenerateFromAudioUseCase(images, context.getString(R.string.error_recording_gone));
        style = preferences.getDefaultStyle();
        ratio = preferences.getDefaultRatio();
        modelId = preferences.getModelId();
        models.setValue(images.getCachedModels());
        publishModel();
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

    /** Puts the choices of an earlier image in the create tab, to change them before making it. */
    public void prepare(GenerationRequest request) {
        setDraft(request.getPrompt(), false);
        style = request.getStyle();
        ratio = request.getRatio();
        negativePrompt = request.getNegativePrompt() != null ? request.getNegativePrompt() : "";
        ModelCatalog catalog = models.getValue();
        if (request.getModelId() != null && catalog != null && catalog.findAvailable(request.getModelId()) != null) {
            modelId = request.getModelId();
            publishModel();
        }
    }

    // Models

    /** Every model the server knows, set up or not. The last list it gave comes first. */
    public LiveData<ModelCatalog> getModels() {
        return models;
    }

    public LiveData<UiState<Void>> getModelsState() {
        return modelsState;
    }

    public void loadModels() {
        if (modelsState.getValue() != null && modelsState.getValue().getStatus() == UiState.Status.LOADING) {
            return;
        }
        modelsState.setValue(UiState.loading());
        images.getModels(new ImageRepository.Callback<ModelCatalog>() {
            @Override
            public void onSuccess(ModelCatalog result) {
                models.setValue(result);
                publishModel();
                modelsState.setValue(UiState.success(null));
            }

            @Override
            public void onError(String errorMessage) {
                modelsState.setValue(UiState.error(errorMessage));
            }
        });
    }

    /** The connection is back: loads the list if it couldn't be loaded without it. */
    public void reloadModelsIfFailed() {
        UiState<Void> current = modelsState.getValue();
        if (current != null && current.getStatus() == UiState.Status.ERROR) {
            loadModels();
        }
    }

    /** The model images will be made with. Null while the server has offered none. */
    public LiveData<AiModel> getChosenModel() {
        return chosenModel;
    }

    private void publishModel() {
        chosenModel.setValue(getModel());
    }

    /** The model images will be made with, or null when the server has offered none yet. */
    @Nullable
    public AiModel getModel() {
        ModelCatalog catalog = models.getValue();
        return catalog != null ? catalog.pick(modelId) : null;
    }

    /** Only a model the server has set up can be chosen; others are ignored. */
    public void setModel(AiModel model) {
        if (!model.isAvailable()) {
            return;
        }
        modelId = model.getId();
        preferences.setModelId(modelId);
        publishModel();
    }

    @Nullable
    private String modelIdToSend() {
        AiModel model = getModel();
        return model != null ? model.getId() : null;
    }

    // Sharing

    /** Whether the next image is shown in Explore, with its prompt. */
    public boolean isShared() {
        if (shared != null) {
            return shared;
        }
        User user = ServiceLocator.auth().getCurrentUser();
        return user != null && user.isDefaultPublic();
    }

    public void setShared(boolean shared) {
        this.shared = shared;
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
        start(new GenerationRequest(draft, style, ratio, negativePrompt, draftFromVoice, modelIdToSend(), isShared()),
                null);
    }

    /** Makes another image with the settings of an earlier one. */
    public void generateAgain(GenerationRequest request) {
        draft = request.getPrompt();
        draftFromVoice = request.isFromVoice();
        style = request.getStyle();
        ratio = request.getRatio();
        negativePrompt = request.getNegativePrompt() != null ? request.getNegativePrompt() : "";
        // The same model when the server still offers it; shared only if the user shares now
        ModelCatalog catalog = models.getValue();
        String model = request.getModelId() != null && catalog != null && catalog.findAvailable(request.getModelId()) != null
                ? request.getModelId() : modelIdToSend();
        start(request.with(model, isShared()), null);
    }

    public void generateFromRecording() {
        GenerationRequest options = new GenerationRequest(
                context.getString(R.string.voice_image), style, ratio, negativePrompt, true, modelIdToSend(), isShared());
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
        ResultCallback callback = new ResultCallback(audio != null);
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
        if (!MintApp.isInForeground() && preferences.isNotifyEnabled()) {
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

        private final boolean fromRecording;

        ResultCallback(boolean fromRecording) {
            this.fromRecording = fromRecording;
        }

        @Override
        public void onSuccess(GenerationResult result) {
            job = null;
            // For recordings the server answers with the words it heard
            HistoryItem creation = result.getItem();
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
            if (!MintApp.isInForeground() && preferences.isNotifyEnabled()) {
                Notifications.showFailed(context, errorMessage);
            }
            state.setValue(UiState.error(errorMessage));
        }
    }
}
