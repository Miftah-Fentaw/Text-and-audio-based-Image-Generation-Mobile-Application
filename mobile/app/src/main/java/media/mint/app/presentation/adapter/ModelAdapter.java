package media.mint.app.presentation.adapter;

import android.annotation.SuppressLint;
import android.content.res.Resources;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.util.Consumer;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import media.mint.app.R;
import media.mint.app.databinding.ItemModelBinding;
import media.mint.app.domain.model.AiModel;
import media.mint.app.presentation.view.Ui;

import java.util.ArrayList;
import java.util.List;

/**
 * Every model the server knows, with the chosen one marked. Models the server hasn't set up are
 * greyed out, can't be picked, and say what the server's .env needs.
 */
public class ModelAdapter extends RecyclerView.Adapter<ModelAdapter.Holder> {

    /** How strongly a model that can't be chosen is shown */
    private static final float UNUSABLE_ALPHA = 0.45f;

    private final Consumer<AiModel> onPick;
    private final boolean detailed;
    private List<AiModel> models = new ArrayList<>();
    @Nullable
    private String chosenId;

    /** @param detailed the whole description, and the shapes and what else the model can do */
    public ModelAdapter(Consumer<AiModel> onPick, boolean detailed) {
        this.onPick = onPick;
        this.detailed = detailed;
    }

    /** A short list, replaced whole */
    @SuppressLint("NotifyDataSetChanged")
    public void setModels(List<AiModel> newModels, @Nullable AiModel chosen) {
        models = new ArrayList<>(newModels);
        chosenId = chosen != null ? chosen.getId() : null;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemModelBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        AiModel model = models.get(position);
        ItemModelBinding binding = holder.binding;
        Resources res = binding.getRoot().getResources();
        boolean usable = model.isAvailable();
        boolean chosen = usable && model.getId().equals(chosenId);
        binding.name.setText(model.getName());
        binding.description.setText(model.getDescription());
        binding.description.setMaxLines(detailed ? Integer.MAX_VALUE : 2);
        Ui.show(binding.description, !model.getDescription().isEmpty());
        binding.meta.setText(meta(res, model, detailed));
        binding.check.setImageResource(usable ? R.drawable.ic_check : R.drawable.ic_block);
        binding.check.setVisibility(chosen || !usable ? View.VISIBLE : View.INVISIBLE);
        binding.item.setSelected(chosen);
        binding.item.setAlpha(usable ? 1f : UNUSABLE_ALPHA);
        ViewCompat.setStateDescription(binding.item, chosen ? res.getString(R.string.chosen)
                : usable ? null : res.getString(R.string.model_not_set_up));
        if (usable) {
            binding.item.setOnClickListener(v -> onPick.accept(model));
        } else {
            binding.item.setOnClickListener(null);
        }
        binding.item.setClickable(usable);
        binding.item.setFocusable(usable);
    }

    /**
     * "OpenAI · Fast", and with details "· 5 shapes · Leave out". For a model that isn't set up,
     * "OpenAI · Not set up · add OPENAI_API_KEY to the server's .env".
     */
    private static String meta(Resources res, AiModel model, boolean detailed) {
        if (!model.isAvailable()) {
            String needs = model.getNeeds() != null
                    ? res.getString(R.string.model_needs, model.getNeeds()) : res.getString(R.string.model_not_set_up);
            return model.getProvider().isEmpty() ? needs : res.getString(R.string.model_meta, model.getProvider(), needs);
        }
        String speed = res.getString(model.getSpeedLabel());
        StringBuilder meta = new StringBuilder(model.getProvider().isEmpty()
                ? speed : res.getString(R.string.model_meta, model.getProvider(), speed));
        if (detailed) {
            int shapes = model.getAspectRatios().size();
            if (shapes > 0) {
                meta.append(" · ").append(res.getQuantityString(R.plurals.model_shapes, shapes, shapes));
            }
            if (model.supportsNegativePrompt()) {
                meta.append(" · ").append(res.getString(R.string.negative_label));
            }
        }
        return meta.toString();
    }

    @Override
    public int getItemCount() {
        return models.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemModelBinding binding;

        Holder(ItemModelBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
