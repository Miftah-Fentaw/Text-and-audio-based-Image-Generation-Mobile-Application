package com.project.imagegeneration.presentation.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.util.Consumer;
import androidx.recyclerview.widget.RecyclerView;

import com.project.imagegeneration.databinding.ItemStyleCardBinding;
import com.project.imagegeneration.domain.model.ImageStyle;
import com.project.imagegeneration.presentation.view.Ui;

/** Every style as a card with a picture of the look and a line about it. */
public class StyleCardAdapter extends RecyclerView.Adapter<StyleCardAdapter.Holder> {

    private final ImageStyle[] styles = ImageStyle.values();
    private final Consumer<ImageStyle> onClick;
    private final ImageStyle current;

    public StyleCardAdapter(ImageStyle current, Consumer<ImageStyle> onClick) {
        this.current = current;
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemStyleCardBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ImageStyle style = styles[position];
        ItemStyleCardBinding binding = holder.binding;
        binding.preview.setRatio(1f);
        binding.preview.setImageResource(style.preview);
        binding.name.setText(style.label);
        binding.description.setText(style.description);
        Ui.show(binding.current, style == current);
        binding.card.setSelected(style == current);
        binding.card.setOnClickListener(v -> onClick.accept(style));
    }

    @Override
    public int getItemCount() {
        return styles.length;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemStyleCardBinding binding;

        Holder(ItemStyleCardBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
