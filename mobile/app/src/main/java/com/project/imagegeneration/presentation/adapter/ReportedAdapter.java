package com.project.imagegeneration.presentation.adapter;

import android.content.res.Resources;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.core.util.Consumer;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.ItemReportedBinding;
import com.project.imagegeneration.domain.model.ReportedImage;
import com.project.imagegeneration.util.Constants;
import com.project.imagegeneration.util.Dates;

import java.util.HashSet;
import java.util.Set;

/** The shared images the user reported, each with a button to show it in Explore again. */
public class ReportedAdapter extends ListAdapter<ReportedImage, ReportedAdapter.Holder> {

    private static final DiffUtil.ItemCallback<ReportedImage> DIFF = new DiffUtil.ItemCallback<ReportedImage>() {
        @Override
        public boolean areItemsTheSame(@NonNull ReportedImage before, @NonNull ReportedImage after) {
            return before.getImage().getId().equals(after.getImage().getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull ReportedImage before, @NonNull ReportedImage after) {
            return before.getReason().equals(after.getReason())
                    && before.getReportedAt().equals(after.getReportedAt())
                    && before.getImage().getThumbnailUrl().equals(after.getImage().getThumbnailUrl());
        }
    };

    private final Consumer<ReportedImage> onOpen;
    private final Consumer<ReportedImage> onShowAgain;
    /** Images whose report is being taken back, so their button can't be pressed twice */
    private final Set<String> busy = new HashSet<>();

    public ReportedAdapter(Consumer<ReportedImage> onOpen, Consumer<ReportedImage> onShowAgain) {
        super(DIFF);
        this.onOpen = onOpen;
        this.onShowAgain = onShowAgain;
    }

    public void setBusy(String imageId, boolean isBusy) {
        boolean changed = isBusy ? busy.add(imageId) : busy.remove(imageId);
        if (!changed) {
            return;
        }
        for (int i = 0; i < getItemCount(); i++) {
            if (getItem(i).getImage().getId().equals(imageId)) {
                notifyItemChanged(i);
            }
        }
    }

    /** The words the report sheet uses for a reason. */
    @StringRes
    public static int reasonLabel(String reason) {
        switch (reason) {
            case "sexual":
                return R.string.report_sexual;
            case "violent":
                return R.string.report_violent;
            case "hateful":
                return R.string.report_hateful;
            case "harassment":
                return R.string.report_harassment;
            case "spam":
                return R.string.report_spam;
            default:
                return R.string.report_other;
        }
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemReportedBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        ReportedImage reported = getItem(position);
        ItemReportedBinding binding = holder.binding;
        Resources res = binding.getRoot().getResources();

        binding.prompt.setText(reported.getImage().getPrompt());
        StringBuilder meta = new StringBuilder(res.getString(R.string.reported_meta,
                res.getString(reasonLabel(reported.getReason())), reported.getImage().getAuthorName()));
        String when = Dates.toDisplay(reported.getReportedAt());
        if (!when.isEmpty()) {
            meta.append(" · ").append(when);
        }
        binding.meta.setText(meta);
        binding.row.setContentDescription(reported.getImage().getPrompt() + ". " + meta);
        binding.row.setOnClickListener(v -> onOpen.accept(reported));
        binding.btnShow.setEnabled(!busy.contains(reported.getImage().getId()));
        binding.btnShow.setOnClickListener(v -> onShowAgain.accept(reported));
        Glide.with(binding.thumb)
                .load(reported.getImage().getThumbnailUrl())
                .timeout(Constants.IMAGE_TIMEOUT_MS)
                .placeholder(R.color.image_placeholder)
                .error(R.drawable.image_error)
                .into(binding.thumb);
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemReportedBinding binding;

        Holder(ItemReportedBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
