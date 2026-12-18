package com.project.imagegeneration.presentation.adapter;

import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.util.Consumer;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.ItemCreationBinding;
import com.project.imagegeneration.databinding.ItemCreationPendingBinding;
import com.project.imagegeneration.databinding.ItemCreationSmallBinding;
import com.project.imagegeneration.domain.model.AspectRatio;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.presentation.view.Motion;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.util.Constants;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Generated images. In the gallery each is as tall as its shape, and the one being made comes
 * first. On the home screen they are small cards in a row.
 */
public class CreationAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_IMAGE = 0;
    private static final int TYPE_SMALL = 1;
    private static final int TYPE_PENDING = 2;
    private static final Object PAYLOAD_SELECTION = new Object();

    /** Opens an image. The card is passed so the image can grow out of it. */
    public interface OnOpen {
        void open(HistoryItem item, View card);
    }

    private final boolean small;
    private final OnOpen onOpen;
    @Nullable
    private Consumer<HistoryItem> onSelect;
    private Set<String> selected = Collections.emptySet();
    private boolean selecting;
    @Nullable
    private final Runnable onPendingClick;
    private List<HistoryItem> items = new ArrayList<>();
    private Set<String> favorites = Collections.emptySet();
    @Nullable
    private AspectRatio pending;

    /** @param small cards for a row, instead of the gallery grid */
    public CreationAdapter(boolean small, OnOpen onOpen, @Nullable Runnable onPendingClick) {
        this.small = small;
        this.onOpen = onOpen;
        this.onPendingClick = onPendingClick;
    }

    public void setItems(List<HistoryItem> newItems) {
        List<HistoryItem> old = items;
        items = new ArrayList<>(newItems);
        DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() {
                return old.size();
            }

            @Override
            public int getNewListSize() {
                return items.size();
            }

            @Override
            public boolean areItemsTheSame(int oldPosition, int newPosition) {
                return old.get(oldPosition).getId().equals(items.get(newPosition).getId());
            }

            @Override
            public boolean areContentsTheSame(int oldPosition, int newPosition) {
                HistoryItem before = old.get(oldPosition);
                HistoryItem after = items.get(newPosition);
                return Objects.equals(before.getImageUrl(), after.getImageUrl())
                        && before.getRatio() == after.getRatio()
                        && before.isFromVoice() == after.isFromVoice()
                        && before.isPublic() == after.isPublic();
            }
        }).dispatchUpdatesTo(new OffsetCallback());
    }

    public void setFavorites(Set<String> favorites) {
        this.favorites = favorites;
        notifyItemRangeChanged(offset(), items.size());
    }

    /** Shows the image being made, in its shape, or hides it with null. */
    public void setPending(@Nullable AspectRatio ratio) {
        if (ratio == pending) {
            return;
        }
        boolean had = pending != null;
        pending = ratio;
        if (had && ratio == null) {
            notifyItemRemoved(0);
        } else if (!had) {
            notifyItemInserted(0);
        } else {
            notifyItemChanged(0);
        }
    }

    /** Long pressing an image, and tapping one while some are chosen, goes here. */
    public void setOnSelect(@Nullable Consumer<HistoryItem> onSelect) {
        this.onSelect = onSelect;
    }

    /** The images that are chosen. Empty leaves choosing. */
    public void setSelected(Set<String> chosen) {
        selected = chosen;
        selecting = !chosen.isEmpty();
        notifyItemRangeChanged(offset(), items.size(), PAYLOAD_SELECTION);
    }

    public int getImageCount() {
        return items.size();
    }

    private int offset() {
        return pending != null ? 1 : 0;
    }

    @Override
    public int getItemViewType(int position) {
        if (pending != null && position == 0) {
            return TYPE_PENDING;
        }
        return small ? TYPE_SMALL : TYPE_IMAGE;
    }

    @Override
    public int getItemCount() {
        return items.size() + offset();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_PENDING) {
            return new PendingHolder(ItemCreationPendingBinding.inflate(inflater, parent, false));
        } else if (viewType == TYPE_SMALL) {
            return new SmallHolder(ItemCreationSmallBinding.inflate(inflater, parent, false));
        }
        return new ImageHolder(ItemCreationBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof PendingHolder) {
            PendingHolder pendingHolder = (PendingHolder) holder;
            pendingHolder.binding.frame.setRatio(pending != null ? pending.ratio : 1f);
            pendingHolder.itemView.setOnClickListener(v -> {
                if (onPendingClick != null) {
                    onPendingClick.run();
                }
            });
            return;
        }
        HistoryItem item = items.get(position - offset());
        View root = holder.itemView;
        ImageView image;
        if (holder instanceof SmallHolder) {
            ItemCreationSmallBinding binding = ((SmallHolder) holder).binding;
            image = binding.image;
            Ui.show(binding.voiceBadge, item.isFromVoice());
            Ui.show(binding.favoriteBadge, favorites.contains(item.getId()));
        } else {
            ItemCreationBinding binding = ((ImageHolder) holder).binding;
            image = binding.image;
            binding.image.setRatio(item.getRatio().ratio);
            Ui.show(binding.voiceBadge, item.isFromVoice());
            Ui.show(binding.publicBadge, item.isPublic());
            Ui.show(binding.favoriteBadge, favorites.contains(item.getId()));
        }
        root.setContentDescription(item.getPromptText());
        ViewCompat.setTransitionName(root, Motion.nameFor(item.getId()));
        root.setOnClickListener(v -> {
            if (selecting && onSelect != null) {
                onSelect.accept(item);
            } else {
                onOpen.open(item, root);
            }
        });
        root.setOnLongClickListener(onSelect == null ? null : v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            onSelect.accept(item);
            return true;
        });
        if (holder instanceof ImageHolder) {
            showSelection(((ImageHolder) holder).binding, item, false);
        }
        Glide.with(image)
                .load(item.getThumbnailUrl())
                .timeout(Constants.IMAGE_TIMEOUT_MS)
                .placeholder(R.color.image_placeholder)
                .error(R.drawable.image_error)
                .transition(DrawableTransitionOptions.withCrossFade(200))
                .into(image);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position, @NonNull List<Object> payloads) {
        if (payloads.contains(PAYLOAD_SELECTION) && holder instanceof ImageHolder) {
            showSelection(((ImageHolder) holder).binding, items.get(position - offset()), true);
            return;
        }
        super.onBindViewHolder(holder, position, payloads);
    }

    /** A chosen image shrinks a little into a tinted frame and shows a check. */
    private void showSelection(ItemCreationBinding binding, HistoryItem item, boolean animate) {
        boolean chosen = selected.contains(item.getId());
        Ui.show(binding.selectCheck, selecting);
        binding.selectCheck.setBackgroundResource(chosen ? R.drawable.bg_circle_brand : R.drawable.bg_select_off);
        binding.selectCheck.setImageResource(chosen ? R.drawable.ic_check : 0);
        binding.getRoot().setBackgroundResource(chosen ? R.drawable.bg_selected_card : 0);
        binding.getRoot().setActivated(chosen);
        float scale = chosen ? 0.9f : 1f;
        if (animate) {
            binding.image.animate().scaleX(scale).scaleY(scale).setDuration(180).start();
        } else {
            binding.image.setScaleX(scale);
            binding.image.setScaleY(scale);
        }
    }

    /** Moves the positions of DiffUtil past the card being made. */
    private class OffsetCallback implements androidx.recyclerview.widget.ListUpdateCallback {
        @Override
        public void onInserted(int position, int count) {
            notifyItemRangeInserted(position + offset(), count);
        }

        @Override
        public void onRemoved(int position, int count) {
            notifyItemRangeRemoved(position + offset(), count);
        }

        @Override
        public void onMoved(int fromPosition, int toPosition) {
            notifyItemMoved(fromPosition + offset(), toPosition + offset());
        }

        @Override
        public void onChanged(int position, int count, @Nullable Object payload) {
            notifyItemRangeChanged(position + offset(), count, payload);
        }
    }

    static class ImageHolder extends RecyclerView.ViewHolder {
        final ItemCreationBinding binding;

        ImageHolder(ItemCreationBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    static class SmallHolder extends RecyclerView.ViewHolder {
        final ItemCreationSmallBinding binding;

        SmallHolder(ItemCreationSmallBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    static class PendingHolder extends RecyclerView.ViewHolder {
        final ItemCreationPendingBinding binding;

        PendingHolder(ItemCreationPendingBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
