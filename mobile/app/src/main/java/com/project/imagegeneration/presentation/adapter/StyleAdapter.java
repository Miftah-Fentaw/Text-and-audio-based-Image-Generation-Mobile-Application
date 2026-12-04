package com.project.imagegeneration.presentation.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.project.imagegeneration.databinding.ItemStyleBinding;
import com.project.imagegeneration.domain.model.ImageStyle;

import java.util.function.Consumer;

public class StyleAdapter extends RecyclerView.Adapter<StyleAdapter.Holder> {

    private final ImageStyle[] styles = ImageStyle.values();
    private final Consumer<ImageStyle> onClick;

    public StyleAdapter(Consumer<ImageStyle> onClick) {
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemStyleBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ImageStyle style = styles[position];
        holder.binding.icon.setImageResource(style.icon);
        holder.binding.name.setText(style.label);
        holder.itemView.setOnClickListener(v -> onClick.accept(style));
    }

    @Override
    public int getItemCount() {
        return styles.length;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemStyleBinding binding;

        Holder(ItemStyleBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
