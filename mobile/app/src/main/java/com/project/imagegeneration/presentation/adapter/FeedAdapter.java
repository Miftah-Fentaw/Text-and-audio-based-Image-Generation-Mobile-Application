package com.project.imagegeneration.presentation.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListUpdateCallback;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.ItemFeedBinding;
import com.project.imagegeneration.domain.model.PublicImage;
import com.project.imagegeneration.presentation.view.Motion;
import com.project.imagegeneration.util.Constants;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Images people shared, in two columns, each as tall as its shape. A spinner follows while more
 * load. A header across both columns can come first.
 */
public class FeedAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_IMAGE = 0;
    private static final int TYPE_FOOTER = 1;
    private static final int TYPE_HEADER = 2;

    public interface OnOpen {
        void open(PublicImage image, View card);
    }

    /** What goes above the images. */
    public interface Header {
        View create(ViewGroup parent);

        void bind(View header);
    }

    private final OnOpen onOpen;
    private List<PublicImage> images = new ArrayList<>();
    private Set<String> favorites = Collections.emptySet();
    private boolean loadingMore;
    private boolean showAuthors = true;
    @Nullable
    private Header header;

    public FeedAdapter(OnOpen onOpen) {
        this.onOpen = onOpen;
    }

    /** Set before the adapter is attached. */
    public void setHeader(@Nullable Header header) {
        this.header = header;
    }

    /** Shows the header again, after what it shows has changed. */
    public void updateHeader() {
        if (header != null) {
            notifyItemChanged(0);
        }
    }

    private int offset() {
        return header != null ? 1 : 0;
    }

    /** On a creator's page every image is theirs. */
    public void setShowAuthors(boolean show) {
        showAuthors = show;
    }

    public void setImages(List<PublicImage> newImages) {
        List<PublicImage> old = images;
        images = new ArrayList<>(newImages);
        DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() {
                return old.size();
            }

            @Override
            public int getNewListSize() {
                return images.size();
            }

            @Override
            public boolean areItemsTheSame(int oldPosition, int newPosition) {
                return old.get(oldPosition).getId().equals(images.get(newPosition).getId());
            }

            @Override
            public boolean areContentsTheSame(int oldPosition, int newPosition) {
                PublicImage before = old.get(oldPosition);
                PublicImage after = images.get(newPosition);
                return before.getThumbnailUrl().equals(after.getThumbnailUrl())
                        && before.getFavoriteCount() == after.getFavoriteCount()
                        && before.getAuthorName().equals(after.getAuthorName());
            }
        }).dispatchUpdatesTo(new ListUpdateCallback() {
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
        });
    }

    public void setFavorites(Set<String> favorites) {
        this.favorites = favorites;
        notifyItemRangeChanged(offset(), images.size());
    }

    public void setLoadingMore(boolean loading) {
        if (loading == loadingMore) {
            return;
        }
        loadingMore = loading;
        if (loading) {
            notifyItemInserted(offset() + images.size());
        } else {
            notifyItemRemoved(offset() + images.size());
        }
    }

    @Override
    public int getItemViewType(int position) {
        if (position < offset()) {
            return TYPE_HEADER;
        }
        return position - offset() < images.size() ? TYPE_IMAGE : TYPE_FOOTER;
    }

    @Override
    public int getItemCount() {
        return offset() + images.size() + (loadingMore ? 1 : 0);
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_FOOTER || viewType == TYPE_HEADER) {
            View view = viewType == TYPE_HEADER && header != null
                    ? header.create(parent) : inflater.inflate(R.layout.item_feed_footer, parent, false);
            StaggeredGridLayoutManager.LayoutParams params = new StaggeredGridLayoutManager.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.setFullSpan(true);
            view.setLayoutParams(params);
            return new RecyclerView.ViewHolder(view) { };
        }
        return new ImageHolder(ItemFeedBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder.getItemViewType() == TYPE_HEADER && header != null) {
            header.bind(holder.itemView);
            return;
        }
        if (!(holder instanceof ImageHolder)) {
            return;
        }
        ItemFeedBinding binding = ((ImageHolder) holder).binding;
        PublicImage image = images.get(position - offset());
        int hearts = image.favoriteCountWith(favorites.contains(image.getId()));

        binding.image.setRatio(image.getRatio().ratio);
        binding.prompt.setText(image.getPrompt());
        binding.heartCount.setText(String.valueOf(hearts));
        binding.hearts.setVisibility(hearts > 0 ? View.VISIBLE : View.GONE);
        binding.avatar.setUser(image.getAuthor());
        binding.author.setText(image.getAuthorName());
        binding.avatar.setVisibility(showAuthors ? View.VISIBLE : View.GONE);
        binding.author.setVisibility(showAuthors ? View.VISIBLE : View.GONE);

        View root = binding.getRoot();
        root.setContentDescription(root.getResources().getQuantityString(R.plurals.feed_item_description, hearts,
                image.getPrompt(), image.getAuthorName(), hearts));
        ViewCompat.setTransitionName(root, Motion.nameFor(image.getId()));
        root.setOnClickListener(v -> onOpen.open(image, root));

        Glide.with(binding.image)
                .load(image.getThumbnailUrl())
                .timeout(Constants.IMAGE_TIMEOUT_MS)
                .placeholder(R.color.image_placeholder)
                .error(R.drawable.image_error)
                .transition(DrawableTransitionOptions.withCrossFade(200))
                .into(binding.image);
    }

    static class ImageHolder extends RecyclerView.ViewHolder {
        final ItemFeedBinding binding;

        ImageHolder(ItemFeedBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
