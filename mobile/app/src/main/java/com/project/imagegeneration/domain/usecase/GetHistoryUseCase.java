package com.project.imagegeneration.domain.usecase;

import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.repository.ImageRepository;

import java.util.List;

public class GetHistoryUseCase {

    private final ImageRepository imageRepository;

    public GetHistoryUseCase(ImageRepository imageRepository) {
        this.imageRepository = imageRepository;
    }

    public void execute(ImageRepository.Callback<List<HistoryItem>> callback) {
        imageRepository.getHistory(callback);
    }
}
