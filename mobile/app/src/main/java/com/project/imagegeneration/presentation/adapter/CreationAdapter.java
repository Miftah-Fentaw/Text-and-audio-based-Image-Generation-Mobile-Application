package com.project.imagegeneration.presentation.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.ItemCreationBinding;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.util.Constants;
import com.project.imagegeneration.util.Dates;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class CreationAdapter extends RecyclerView.Adapter<CreationAdapter.Holder> {

    private final List<HistoryItem> items = new ArrayList<>();
    private final Consumer<HistoryItem> onClick;

    public CreationAdapter(Consumer<HistoryItem> onClick) {
        this.onClick = onClick;
    }

    public void setItems(List<HistoryItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemCreationBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        HistoryItem item = items.get(position);
        holder.binding.prompt.setText(item.getPromptText());
        holder.binding.date.setText(Dates.toDisplay(item.getCreatedAt()));
        Ui.show(holder.binding.voiceBadge, item.isFromVoice());
        holder.itemView.setOnClickListener(v -> onClick.accept(item));
        Glide.with(holder.itemView)
                .load(item.getImageUrl())
                .timeout(Constants.IMAGE_TIMEOUT_MS)
                .placeholder(R.color.peach)
                .error(R.drawable.image_error)
                .into(holder.binding.image);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemCreationBinding binding;

        Holder(ItemCreationBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
