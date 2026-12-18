package com.project.imagegeneration.domain.repository;

import com.project.imagegeneration.domain.model.GenerationRequest;
import com.project.imagegeneration.domain.model.GenerationResult;
import com.project.imagegeneration.domain.model.ModelCatalog;

import java.io.File;

/** Making images on the server. Callbacks are delivered on the main thread. */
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

    /** The models the server offers. Falls back to the last list it gave when it can't be reached. */
    void getModels(Callback<ModelCatalog> callback);

    /** The last list of models, without asking the server. Never null. */
    ModelCatalog getCachedModels();

    /** Checks that the server answers. Returns a short description of what it said. */
    void checkServer(Callback<String> callback);
}
