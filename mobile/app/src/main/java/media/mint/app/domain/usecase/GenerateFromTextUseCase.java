package media.mint.app.domain.usecase;

import androidx.annotation.Nullable;

import media.mint.app.domain.model.GenerationRequest;
import media.mint.app.domain.model.GenerationResult;
import media.mint.app.domain.repository.ImageRepository;

public class GenerateFromTextUseCase {

    private final ImageRepository imageRepository;
    private final String emptyMessage;

    /** @param emptyMessage shown when there are no words to send */
    public GenerateFromTextUseCase(ImageRepository imageRepository, String emptyMessage) {
        this.imageRepository = imageRepository;
        this.emptyMessage = emptyMessage;
    }

    @Nullable
    public ImageRepository.Job execute(GenerationRequest request, ImageRepository.Callback<GenerationResult> callback) {
        if (request.getPrompt().isEmpty()) {
            callback.onError(emptyMessage);
            return null;
        }
        return imageRepository.generate(request, callback);
    }
}
