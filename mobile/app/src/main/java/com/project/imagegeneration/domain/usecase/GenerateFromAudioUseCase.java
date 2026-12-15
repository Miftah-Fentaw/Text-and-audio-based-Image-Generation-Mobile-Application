package com.project.imagegeneration.domain.usecase;

import androidx.annotation.Nullable;

import com.project.imagegeneration.domain.model.GenerationRequest;
import com.project.imagegeneration.domain.model.GenerationResult;
import com.project.imagegeneration.domain.repository.ImageRepository;

import java.io.File;

public class GenerateFromAudioUseCase {

    private final ImageRepository imageRepository;
    private final String missingMessage;

    /** @param missingMessage shown when the recording is gone */
    public GenerateFromAudioUseCase(ImageRepository imageRepository, String missingMessage) {
        this.imageRepository = imageRepository;
        this.missingMessage = missingMessage;
    }

    @Nullable
    public ImageRepository.Job execute(@Nullable File audioFile, GenerationRequest options,
                                       ImageRepository.Callback<GenerationResult> callback) {
        if (audioFile == null || !audioFile.exists()) {
            callback.onError(missingMessage);
            return null;
        }
        return imageRepository.generateFromAudio(audioFile, options, callback);
    }
}
