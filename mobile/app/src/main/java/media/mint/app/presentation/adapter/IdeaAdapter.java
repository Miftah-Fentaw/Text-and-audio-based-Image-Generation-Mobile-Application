package media.mint.app.presentation.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.util.Consumer;
import androidx.recyclerview.widget.RecyclerView;

import media.mint.app.databinding.ItemIdeaBinding;
import media.mint.app.domain.model.Idea;
import media.mint.app.presentation.view.Ui;

import java.util.ArrayList;
import java.util.List;

/** Ideas from the server as cards, each with its picture, title and style. */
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
        Ui.loadPicture(holder.binding.image, idea.getPictureUrl());
        holder.binding.title.setText(idea.getTitle());
        Ui.show(holder.binding.style, !idea.getStyle().isAuto());
        holder.binding.style.setText(idea.getStyle().getName());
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
