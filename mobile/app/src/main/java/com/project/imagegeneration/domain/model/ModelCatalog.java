package com.project.imagegeneration.domain.model;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/** The models the server offers right now, and what it can do with recordings. */
public class ModelCatalog {

    private final List<AiModel> models;
    @Nullable
    private final String defaultId;
    private final boolean voiceOnServer;

    public ModelCatalog(List<AiModel> models, @Nullable String defaultId, boolean voiceOnServer) {
        this.models = new ArrayList<>(models);
        this.defaultId = defaultId;
        this.voiceOnServer = voiceOnServer;
    }

    public List<AiModel> getModels() {
        return models;
    }

    public boolean isEmpty() {
        return models.isEmpty();
    }

    /** Whether the server can turn recordings into words. */
    public boolean isVoiceOnServer() {
        return voiceOnServer;
    }

    @Nullable
    public AiModel find(@Nullable String id) {
        for (AiModel model : models) {
            if (model.getId().equals(id)) {
                return model;
            }
        }
        return null;
    }

    /** The model with this id, else the server's default, else the first; null when there are none. */
    @Nullable
    public AiModel pick(@Nullable String id) {
        AiModel chosen = find(id);
        if (chosen == null) {
            chosen = find(defaultId);
        }
        return chosen != null ? chosen : (models.isEmpty() ? null : models.get(0));
    }
}
