package com.project.imagegeneration.domain.repository;

import com.project.imagegeneration.domain.model.GenerationRequest;
import com.project.imagegeneration.domain.model.GenerationResult;
import com.project.imagegeneration.domain.model.HistoryItem;

import java.io.File;
import java.util.List;

/** Callbacks are delivered on the main thread. */
public interface ImageRepository {

    interface Callback<T> {
        void onSuccess(T result);
        void onError(String errorMessage);
    }

    /** A running request. No callback is delivered after it is cancelled. */
    interface Job {
        /** Stops waiting, and asks the server to stop too when it already knows the image. */
        void cancel();
    }

    Job generate(GenerationRequest request, Callback<GenerationResult> callback);

    /** Sends a recording for the server to turn into words, with the options of the request. */
    Job generateFromAudio(File audioFile, GenerationRequest options, Callback<GenerationResult> callback);

    void getHistory(Callback<List<HistoryItem>> callback);

    /** Asks the server to delete an image. Failures are ignored: the phone forgets it anyway. */
    void deleteGeneration(String id);

    /** Checks that the server answers. Returns a short description of what it said. */
    void checkServer(Callback<String> callback);
}
