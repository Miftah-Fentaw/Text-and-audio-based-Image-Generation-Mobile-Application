package com.project.imagegeneration.domain.usecase;

import androidx.annotation.Nullable;

import com.project.imagegeneration.domain.model.GenerationResult;
import com.project.imagegeneration.domain.repository.ImageRepository;

public class GenerateFromTextUseCase {

    private final ImageRepository imageRepository;

    public GenerateFromTextUseCase(ImageRepository imageRepository) {
        this.imageRepository = imageRepository;
    }

    @Nullable
    public ImageRepository.Job execute(String prompt, ImageRepository.Callback<GenerationResult> callback) {
        if (prompt == null || prompt.trim().isEmpty()) {
            callback.onError("Describe what you want to see first.");
            return null;
        }
        return imageRepository.generateFromText(prompt.trim(), callback);
    }
}
