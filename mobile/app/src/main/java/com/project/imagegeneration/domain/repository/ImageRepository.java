package com.project.imagegeneration.domain.repository;

import com.project.imagegeneration.domain.model.GenerationResult;
import com.project.imagegeneration.domain.model.HistoryItem;

import java.io.File;
import java.util.List;

public interface ImageRepository {

    interface Callback<T> {
        void onSuccess(T result);
        void onError(String errorMessage);
    }

    /** A running request. No callback is delivered after it is cancelled. */
    interface Job {
        void cancel();
    }

    Job generateFromText(String prompt, Callback<GenerationResult> callback);

    Job generateFromAudio(File audioFile, Callback<GenerationResult> callback);

    void getHistory(Callback<List<HistoryItem>> callback);
}
