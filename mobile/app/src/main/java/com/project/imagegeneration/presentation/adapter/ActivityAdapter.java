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
import com.project.imagegeneration.databinding.ItemActivityBinding;
import com.project.imagegeneration.domain.model.Activity;
import com.project.imagegeneration.domain.model.User;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.util.Constants;
import com.project.imagegeneration.util.Dates;

/** Hearts other people gave the user's images. The ones since the last visit are marked new. */
public class ActivityAdapter extends ListAdapter<Activity, ActivityAdapter.Holder> {

    private static final DiffUtil.ItemCallback<Activity> DIFF = new DiffUtil.ItemCallback<Activity>() {
        @Override
        public boolean areItemsTheSame(@NonNull Activity before, @NonNull Activity after) {
            return before.getKey().equals(after.getKey());
        }

        @Override
        public boolean areContentsTheSame(@NonNull Activity before, @NonNull Activity after) {
            return before.getAt().equals(after.getAt()) && before.isImagePublic() == after.isImagePublic()
                    && before.getBy().getName().equals(after.getBy().getName())
                    && before.getThumbnailUrl().equals(after.getThumbnailUrl());
        }
    };

    private final Consumer<Activity> onOpenImage;
    private final Consumer<Activity> onOpenPerson;
    private final long seenBefore;

    /** @param seenBefore when the user last looked, in milliseconds since 1970; later hearts are new */
    public ActivityAdapter(Consumer<Activity> onOpenImage, Consumer<Activity> onOpenPerson, long seenBefore) {
        super(DIFF);
        this.onOpenImage = onOpenImage;
        this.onOpenPerson = onOpenPerson;
        this.seenBefore = seenBefore;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemActivityBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Activity activity = getItem(position);
        ItemActivityBinding binding = holder.binding;
        Resources res = binding.getRoot().getResources();
        User by = activity.getBy();

        binding.avatar.setUser(by);
        binding.avatar.setContentDescription(res.getString(R.string.open_person, by.getName()));
        binding.avatar.setOnClickListener(v -> onOpenPerson.accept(activity));
        binding.name.setText(by.getName());
        binding.what.setText(res.getString(R.string.activity_hearted, activity.getPrompt()));

        long time = Dates.parse(activity.getAt());
        StringBuilder meta = new StringBuilder();
        if (time > 0) {
            meta.append(DateUtils.getRelativeTimeSpanString(time, System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE));
        }
        if (!activity.isImagePublic()) {
            meta.append(meta.length() > 0 ? " · " : "").append(res.getString(R.string.activity_private_now));
        }
        binding.meta.setText(meta);
        Ui.show(binding.meta, meta.length() > 0);
        boolean fresh = seenBefore > 0 && time > seenBefore;
        Ui.show(binding.fresh, fresh);

        binding.row.setContentDescription((fresh ? res.getString(R.string.activity_new) + ". " : "")
                + by.getName() + ". " + binding.what.getText() + ". " + meta);
        binding.row.setOnClickListener(v -> onOpenImage.accept(activity));
        Glide.with(binding.thumb)
                .load(activity.getThumbnailUrl())
                .timeout(Constants.IMAGE_TIMEOUT_MS)
                .placeholder(R.color.image_placeholder)
                .error(R.drawable.image_error)
                .into(binding.thumb);
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemActivityBinding binding;

        Holder(ItemActivityBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
