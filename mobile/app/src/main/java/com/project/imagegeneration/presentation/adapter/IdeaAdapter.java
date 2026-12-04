package com.project.imagegeneration.presentation.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.project.imagegeneration.databinding.ItemIdeaBinding;
import com.project.imagegeneration.domain.model.Idea;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class IdeaAdapter extends RecyclerView.Adapter<IdeaAdapter.Holder> {

    private final List<Idea> ideas = new ArrayList<>();
    private final Consumer<Idea> onClick;

    public IdeaAdapter(Consumer<Idea> onClick) {
        this.onClick = onClick;
    }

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
