package com.project.imagegeneration.domain.usecase;

import com.project.imagegeneration.domain.model.GenerationResult;
import com.project.imagegeneration.domain.repository.ImageRepository;

public class GenerateFromTextUseCase {

    private final ImageRepository imageRepository;

    public GenerateFromTextUseCase(ImageRepository imageRepository) {
        this.imageRepository = imageRepository;
    }

    public void execute(String prompt, ImageRepository.Callback<GenerationResult> callback) {
        if (prompt == null || prompt.trim().isEmpty()) {
            callback.onError("Prompt cannot be empty");
            return;
        }
        imageRepository.generateFromText(prompt.trim(), callback);
    }
}
