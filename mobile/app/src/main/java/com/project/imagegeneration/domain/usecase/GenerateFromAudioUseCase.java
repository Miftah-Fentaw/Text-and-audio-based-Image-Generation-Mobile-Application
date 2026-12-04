package com.project.imagegeneration.domain.usecase;

import androidx.annotation.Nullable;

import com.project.imagegeneration.domain.model.GenerationResult;
import com.project.imagegeneration.domain.repository.ImageRepository;

import java.io.File;

public class GenerateFromAudioUseCase {

    private final ImageRepository imageRepository;

    public GenerateFromAudioUseCase(ImageRepository imageRepository) {
        this.imageRepository = imageRepository;
    }

    @Nullable
    public ImageRepository.Job execute(File audioFile, ImageRepository.Callback<GenerationResult> callback) {
        if (audioFile == null || !audioFile.exists()) {
            callback.onError("The recording is no longer available. Record it again.");
            return null;
        }
        return imageRepository.generateFromAudio(audioFile, callback);
    }
}
