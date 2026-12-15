package com.project.imagegeneration.presentation.adapter;

import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.util.Consumer;
import androidx.recyclerview.widget.RecyclerView;

import com.project.imagegeneration.databinding.ItemStyleBinding;
import com.project.imagegeneration.domain.model.ImageStyle;
import com.project.imagegeneration.presentation.view.Ui;

/** The styles side by side. One can be marked as chosen. */
public class StyleAdapter extends RecyclerView.Adapter<StyleAdapter.Holder> {

    private static final ColorMatrixColorFilter GREY;

    static {
        ColorMatrix matrix = new ColorMatrix();
        matrix.setSaturation(0f);
        GREY = new ColorMatrixColorFilter(matrix);
    }

    private final ImageStyle[] styles = ImageStyle.values();
    private final Consumer<ImageStyle> onClick;
    @Nullable
    private ImageStyle selected;

    public StyleAdapter(Consumer<ImageStyle> onClick) {
        this.onClick = onClick;
    }

    /** Null marks none. */
    public void setSelected(@Nullable ImageStyle style) {
        ImageStyle before = selected;
        selected = style;
        if (before != null) {
            notifyItemChanged(before.ordinal());
        }
        if (style != null) {
            notifyItemChanged(style.ordinal());
        }
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemStyleBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ImageStyle style = styles[position];
        boolean chosen = style == selected;
        holder.binding.picture.setImageResource(style.preview);
        holder.binding.picture.setColorFilter(style.isMonochrome() ? GREY : null);
        holder.binding.label.setText(style.label);
        holder.binding.frame.setSelected(chosen);
        holder.binding.item.setSelected(chosen);
        Ui.show(holder.binding.check, chosen);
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
