package com.project.imagegeneration.presentation.view.tools;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;

import com.google.android.material.chip.Chip;
import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentStatsBinding;
import com.project.imagegeneration.databinding.ItemStatBarBinding;
import com.project.imagegeneration.databinding.ItemWeekDayBinding;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.usecase.CreationStats;
import com.project.imagegeneration.domain.usecase.DailyIdeas;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.view.creations.GalleryFragment;
import com.project.imagegeneration.util.ServiceLocator;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;

/** What the user made, how, and in which styles and shapes. Worked out on the phone from the gallery. */
public class StatsFragment extends Fragment {

    /** How many styles and shapes are listed */
    private static final int TOP = 4;

    private FragmentStatsBinding binding;
    private boolean animate;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentStatsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Navigator navigator = Navigator.from(this);
        Ui.setUpHeader(this, binding.header, R.string.stats_title);
        Ui.setUpEmpty(binding.empty, R.string.stats_empty_title, R.string.stats_empty_message,
                R.string.nav_create, () -> navigator.openTyping(null, null));
        binding.statImages.setOnClickListener(v -> navigator.selectTab(Navigator.Tab.GALLERY));
        binding.statSpoken.setOnClickListener(v -> navigator.open(GalleryFragment.showing(GalleryFragment.FILTER_VOICE)));
        binding.statFavorites.setOnClickListener(v -> navigator.open(GalleryFragment.showing(GalleryFragment.FILTER_FAVORITES)));

        animate = savedInstanceState == null;
        LiveData<List<HistoryItem>> creations = ServiceLocator.library().getCreations();
        LiveData<Set<String>> favorites = ServiceLocator.library().getFavorites();
        creations.observe(getViewLifecycleOwner(), items -> show(items, favorites.getValue()));
        favorites.observe(getViewLifecycleOwner(), ids -> show(creations.getValue(), ids));
    }

    private void show(@Nullable List<HistoryItem> items, @Nullable Set<String> favorites) {
        if (items == null) {
            return;
        }
        CreationStats stats = CreationStats.from(items, favorites != null ? favorites.size() : 0,
                System.currentTimeMillis(), TimeZone.getDefault());
        Ui.show(binding.empty.empty, stats.total == 0);
        Ui.show(binding.scroll, stats.total > 0);
        if (stats.total == 0) {
            return;
        }
        binding.countImages.setText(String.valueOf(stats.total));
        binding.countSpoken.setText(String.valueOf(stats.spoken));
        binding.countFavorites.setText(String.valueOf(stats.favorites));

        binding.streak.setText(stats.streak > 0
                ? getResources().getQuantityString(R.plurals.stats_streak, stats.streak, stats.streak)
                : getString(R.string.stats_no_streak));
        binding.activeDays.setText(getResources().getQuantityString(R.plurals.stats_active_days,
                stats.activeDays, stats.activeDays));

        showWeek(stats.week);
        showSplit(stats);
        showBars(binding.styles, stats.styles, stats.total, style -> style.label);
        showBars(binding.shapes, stats.shapes, stats.total, shape -> shape.label);
        showWords(stats.words);
        // Only the first time the numbers come in
        animate = false;
    }

    private void showWeek(int[] week) {
        binding.week.removeAllViews();
        int most = 1;
        for (int count : week) {
            most = Math.max(most, count);
        }
        int tallest = Ui.dp(requireContext(), 96);
        int lowest = Ui.dp(requireContext(), 4);
        long now = System.currentTimeMillis();
        SimpleDateFormat letter = new SimpleDateFormat("EEEEE", Locale.getDefault());
        SimpleDateFormat name = new SimpleDateFormat("EEEE", Locale.getDefault());
        for (int i = 0; i < week.length; i++) {
            ItemWeekDayBinding day = ItemWeekDayBinding.inflate(getLayoutInflater(), binding.week, false);
            Date date = new Date(now - (week.length - 1 - i) * DailyIdeas.DAY_MILLIS);
            boolean today = i == week.length - 1;
            day.count.setText(week[i] > 0 ? String.valueOf(week[i]) : "");
            day.day.setText(letter.format(date));
            day.day.setTextColor(requireContext().getColor(today ? R.color.text_primary : R.color.text_tertiary));
            day.bar.setBackgroundResource(week[i] > 0 ? R.drawable.bg_bar : R.drawable.bg_bar_track);
            ViewGroup.LayoutParams params = day.bar.getLayoutParams();
            params.height = Math.max(lowest, Math.round(tallest * week[i] / (float) most));
            day.bar.setLayoutParams(params);
            day.getRoot().setContentDescription(getResources().getQuantityString(R.plurals.stats_day,
                    week[i], name.format(date), week[i]));
            if (animate) {
                day.bar.setPivotY(params.height);
                day.bar.setScaleY(0f);
                day.bar.animate().scaleY(1f).setStartDelay(50L * i).setDuration(420)
                        .setInterpolator(new DecelerateInterpolator(1.8f)).start();
            }
            binding.week.addView(day.getRoot());
        }
    }

    private void showSplit(CreationStats stats) {
        setWeight(binding.splitTyped, stats.getTyped());
        setWeight(binding.splitSpoken, stats.spoken);
        // No gap when one side is empty
        Ui.show(binding.splitGap, stats.getTyped() > 0 && stats.spoken > 0);
        binding.typed.setText(getString(R.string.stats_typed, stats.getTyped()));
        binding.spoken.setText(getString(R.string.stats_spoken, stats.spoken));
        if (animate) {
            binding.split.setPivotX(0f);
            binding.split.setScaleX(0f);
            binding.split.animate().scaleX(1f).setDuration(520).setInterpolator(new DecelerateInterpolator(1.8f)).start();
        }
    }

    /** The name of a style or shape */
    private interface Label<T> {
        @StringRes
        int of(T value);
    }

    private <T> void showBars(LinearLayout list, List<CreationStats.Count<T>> counts, int total, Label<T> label) {
        list.removeAllViews();
        for (int i = 0; i < Math.min(TOP, counts.size()); i++) {
            CreationStats.Count<T> count = counts.get(i);
            ItemStatBarBinding bar = ItemStatBarBinding.inflate(getLayoutInflater(), list, false);
            bar.name.setText(label.of(count.value));
            bar.count.setText(getResources().getQuantityString(R.plurals.image_count, count.count, count.count));
            setWeight(bar.fill, count.count);
            setWeight(bar.rest, total - count.count);
            if (animate) {
                bar.fill.setPivotX(0f);
                bar.fill.setScaleX(0f);
                bar.fill.animate().scaleX(1f).setStartDelay(60L * i).setDuration(480)
                        .setInterpolator(new DecelerateInterpolator(1.8f)).start();
            }
            list.addView(bar.getRoot());
        }
    }

    private void showWords(List<CreationStats.Count<String>> words) {
        binding.words.removeAllViews();
        Ui.show(binding.wordsTitle, !words.isEmpty());
        for (CreationStats.Count<String> word : words) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.view_detail_chip, binding.words, false);
            chip.setText(getString(R.string.stats_word, word.value, word.count));
            binding.words.addView(chip);
        }
    }

    private static void setWeight(View view, float weight) {
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) view.getLayoutParams();
        params.weight = weight;
        view.setLayoutParams(params);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
