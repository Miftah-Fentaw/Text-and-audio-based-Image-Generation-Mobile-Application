package media.mint.app.presentation.adapter;

import android.annotation.SuppressLint;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.util.Consumer;
import androidx.recyclerview.widget.RecyclerView;

import media.mint.app.databinding.ItemStyleBinding;
import media.mint.app.domain.model.ImageStyle;
import media.mint.app.presentation.view.Ui;

import java.util.ArrayList;
import java.util.List;

/** The styles the server offers, side by side, each with a picture. One can be marked as chosen. */
public class StyleAdapter extends RecyclerView.Adapter<StyleAdapter.Holder> {

    private static final ColorMatrixColorFilter GREY;

    static {
        ColorMatrix matrix = new ColorMatrix();
        matrix.setSaturation(0f);
        GREY = new ColorMatrixColorFilter(matrix);
    }

    private final List<ImageStyle> styles = new ArrayList<>();
    private final Consumer<ImageStyle> onClick;
    @Nullable
    private ImageStyle selected;

    public StyleAdapter(Consumer<ImageStyle> onClick) {
        this.onClick = onClick;
    }

    /** A short list, replaced whole when the server's styles change */
    @SuppressLint("NotifyDataSetChanged")
    public void setStyles(List<ImageStyle> newStyles) {
        styles.clear();
        styles.addAll(newStyles);
        notifyDataSetChanged();
    }

    /** Null marks none. */
    public void setSelected(@Nullable ImageStyle style) {
        ImageStyle before = selected;
        selected = style;
        if (before != null && styles.contains(before)) {
            notifyItemChanged(styles.indexOf(before));
        }
        if (style != null && styles.contains(style)) {
            notifyItemChanged(styles.indexOf(style));
        }
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemStyleBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ImageStyle style = styles.get(position);
        boolean chosen = style.equals(selected);
        Ui.loadPicture(holder.binding.picture, style.getPictureUrl());
        holder.binding.picture.setColorFilter(style.isMonochrome() ? GREY : null);
        holder.binding.label.setText(style.getName());
        holder.binding.frame.setSelected(chosen);
        holder.binding.item.setSelected(chosen);
        Ui.show(holder.binding.check, chosen);
        holder.itemView.setOnClickListener(v -> onClick.accept(style));
    }

    @Override
    public int getItemCount() {
        return styles.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemStyleBinding binding;

        Holder(ItemStyleBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
