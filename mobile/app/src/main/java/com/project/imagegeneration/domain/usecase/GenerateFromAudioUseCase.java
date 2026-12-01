package com.project.imagegeneration.domain.usecase;

import com.project.imagegeneration.domain.model.GenerationResult;
import com.project.imagegeneration.domain.repository.ImageRepository;

import java.io.File;

public class GenerateFromAudioUseCase {

    private final ImageRepository imageRepository;

    public GenerateFromAudioUseCase(ImageRepository imageRepository) {
        this.imageRepository = imageRepository;
    }

    public void execute(File audioFile, ImageRepository.Callback<GenerationResult> callback) {
        if (audioFile == null || !audioFile.exists()) {
            callback.onError("Audio file does not exist");
            return;
        }
        imageRepository.generateFromAudio(audioFile, callback);
    }
}
