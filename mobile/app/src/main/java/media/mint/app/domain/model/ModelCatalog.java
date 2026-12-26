package media.mint.app.domain.model;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Every model the server knows, the ones set up first, and what it can do with recordings. Only
 * available models are ever chosen.
 */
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

    /** Every model, the ones that can be chosen first, otherwise in the server's order. */
    public List<AiModel> getReadyFirst() {
        List<AiModel> sorted = new ArrayList<>();
        for (AiModel model : models) {
            if (model.isAvailable()) {
                sorted.add(model);
            }
        }
        for (AiModel model : models) {
            if (!model.isAvailable()) {
                sorted.add(model);
            }
        }
        return sorted;
    }

    /** True when the server listed no models at all. */
    public boolean isEmpty() {
        return models.isEmpty();
    }

    public int getAvailableCount() {
        int count = 0;
        for (AiModel model : models) {
            if (model.isAvailable()) {
                count++;
            }
        }
        return count;
    }

    /** Whether at least one model can be chosen. */
    public boolean hasAvailable() {
        return getAvailableCount() > 0;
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

    /** The model with this id when it can be chosen, else null. */
    @Nullable
    public AiModel findAvailable(@Nullable String id) {
        AiModel model = find(id);
        return model != null && model.isAvailable() ? model : null;
    }

    /**
     * The model with this id, else the server's default, else the first that can be chosen; null when
     * none can be.
     */
    @Nullable
    public AiModel pick(@Nullable String id) {
        AiModel chosen = findAvailable(id);
        if (chosen == null) {
            chosen = findAvailable(defaultId);
        }
        if (chosen == null) {
            for (AiModel model : models) {
                if (model.isAvailable()) {
                    return model;
                }
            }
        }
        return chosen;
    }
}
