package com.project.imagegeneration.presentation.adapter;

import android.content.res.Resources;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.util.Consumer;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.ItemPromptBinding;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.util.Constants;
import com.project.imagegeneration.util.Dates;

import java.util.Objects;

/** Prompts used before, each with how often it was used and its last image. */
public class PromptAdapter extends ListAdapter<PromptAdapter.Entry, PromptAdapter.Holder> {

    /** One prompt, and the latest image made from it. */
    public static class Entry {
        public final String prompt;
        public final HistoryItem latest;
        public final int uses;

        public Entry(String prompt, HistoryItem latest, int uses) {
            this.prompt = prompt;
            this.latest = latest;
            this.uses = uses;
        }
    }

    private static final DiffUtil.ItemCallback<Entry> DIFF = new DiffUtil.ItemCallback<Entry>() {
        @Override
        public boolean areItemsTheSame(@NonNull Entry before, @NonNull Entry after) {
            return before.prompt.equalsIgnoreCase(after.prompt);
        }

        @Override
        public boolean areContentsTheSame(@NonNull Entry before, @NonNull Entry after) {
            return before.prompt.equals(after.prompt) && before.uses == after.uses
                    && before.latest.getId().equals(after.latest.getId())
                    && Objects.equals(before.latest.getImageUrl(), after.latest.getImageUrl());
        }
    };

    private final Consumer<Entry> onUse;
    private final Consumer<Entry> onCopy;

    public PromptAdapter(Consumer<Entry> onUse, Consumer<Entry> onCopy) {
        super(DIFF);
        this.onUse = onUse;
        this.onCopy = onCopy;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemPromptBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Entry entry = getItem(position);
        ItemPromptBinding binding = holder.binding;
        Resources res = binding.getRoot().getResources();
        binding.prompt.setText(entry.prompt);
        binding.source.setImageResource(entry.latest.isFromVoice() ? R.drawable.ic_mic : R.drawable.ic_keyboard);

        StringBuilder meta = new StringBuilder(res.getQuantityString(R.plurals.prompt_times, entry.uses, entry.uses));
        meta.append(" · ").append(res.getString(entry.latest.getStyle().label));
        long time = Dates.parse(entry.latest.getCreatedAt());
        if (time > 0) {
            meta.append(" · ").append(DateUtils.getRelativeTimeSpanString(time, System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE));
        }
        binding.meta.setText(meta);

        binding.row.setContentDescription(entry.prompt + ". " + meta);
        binding.row.setOnClickListener(v -> onUse.accept(entry));
        binding.btnCopy.setOnClickListener(v -> onCopy.accept(entry));
        Glide.with(binding.thumb)
                .load(entry.latest.getThumbnailUrl())
                .timeout(Constants.IMAGE_TIMEOUT_MS)
                .placeholder(R.color.image_placeholder)
                .error(R.drawable.image_error)
                .into(binding.thumb);
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemPromptBinding binding;

        Holder(ItemPromptBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
