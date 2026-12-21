package media.mint.app.presentation.adapter;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.util.Consumer;
import androidx.recyclerview.widget.RecyclerView;

import media.mint.app.databinding.ItemStyleCardBinding;
import media.mint.app.domain.model.ImageStyle;
import media.mint.app.presentation.view.Ui;

import java.util.ArrayList;
import java.util.List;

/** Every style the server offers as a card with a picture of the look and a line about it. */
public class StyleCardAdapter extends RecyclerView.Adapter<StyleCardAdapter.Holder> {

    private final List<ImageStyle> styles = new ArrayList<>();
    private final Consumer<ImageStyle> onClick;
    private final ImageStyle current;

    public StyleCardAdapter(ImageStyle current, Consumer<ImageStyle> onClick) {
        this.current = current;
        this.onClick = onClick;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void setStyles(List<ImageStyle> newStyles) {
        styles.clear();
        styles.addAll(newStyles);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemStyleCardBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ImageStyle style = styles.get(position);
        ItemStyleCardBinding binding = holder.binding;
        binding.preview.setRatio(1f);
        Ui.loadPicture(binding.preview, style.getPictureUrl());
        binding.name.setText(style.getName());
        binding.description.setText(style.getDescription());
        Ui.show(binding.description, !style.getDescription().isEmpty());
        Ui.show(binding.current, style.equals(current));
        binding.card.setSelected(style.equals(current));
        binding.card.setOnClickListener(v -> onClick.accept(style));
    }

    @Override
    public int getItemCount() {
        return styles.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemStyleCardBinding binding;

        Holder(ItemStyleCardBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
