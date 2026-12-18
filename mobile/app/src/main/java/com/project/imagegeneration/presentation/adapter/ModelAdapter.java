package com.project.imagegeneration.presentation.adapter;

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

import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.ItemModelBinding;
import com.project.imagegeneration.domain.model.AiModel;
import com.project.imagegeneration.presentation.view.Ui;

import java.util.ArrayList;
import java.util.List;

/** The models the server offers, with the chosen one marked. */
public class ModelAdapter extends RecyclerView.Adapter<ModelAdapter.Holder> {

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
        boolean chosen = model.getId().equals(chosenId);
        binding.name.setText(model.getName());
        binding.description.setText(model.getDescription());
        binding.description.setMaxLines(detailed ? Integer.MAX_VALUE : 2);
        Ui.show(binding.description, !model.getDescription().isEmpty());
        binding.meta.setText(meta(res, model, detailed));
        binding.check.setVisibility(chosen ? View.VISIBLE : View.INVISIBLE);
        binding.item.setSelected(chosen);
        ViewCompat.setStateDescription(binding.item, chosen ? res.getString(R.string.chosen) : null);
        binding.item.setOnClickListener(v -> onPick.accept(model));
    }

    /** "OpenAI · Fast", and with details "· 5 shapes · Leave out" */
    private static String meta(Resources res, AiModel model, boolean detailed) {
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
