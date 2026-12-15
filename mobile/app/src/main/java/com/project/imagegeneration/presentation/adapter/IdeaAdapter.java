package com.project.imagegeneration.presentation.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.util.Consumer;
import androidx.recyclerview.widget.RecyclerView;

import com.project.imagegeneration.databinding.ItemIdeaBinding;
import com.project.imagegeneration.domain.model.Idea;
import com.project.imagegeneration.domain.model.ImageStyle;
import com.project.imagegeneration.presentation.view.Ui;

import java.util.ArrayList;
import java.util.List;

public class IdeaAdapter extends RecyclerView.Adapter<IdeaAdapter.Holder> {

    private final List<Idea> ideas = new ArrayList<>();
    private final Consumer<Idea> onClick;

    public IdeaAdapter(Consumer<Idea> onClick) {
        this.onClick = onClick;
    }

    @android.annotation.SuppressLint("NotifyDataSetChanged")
    public void setIdeas(List<Idea> newIdeas) {
        ideas.clear();
        ideas.addAll(newIdeas);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemIdeaBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Idea idea = ideas.get(position);
        holder.binding.image.setImageResource(idea.getPicture());
        holder.binding.title.setText(idea.getTitle());
        Ui.show(holder.binding.style, idea.getStyle() != ImageStyle.ANY);
        holder.binding.style.setText(idea.getStyle().label);
        holder.itemView.setContentDescription(idea.getTitle());
        holder.itemView.setOnClickListener(v -> onClick.accept(idea));
    }

    @Override
    public int getItemCount() {
        return ideas.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemIdeaBinding binding;

        Holder(ItemIdeaBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
