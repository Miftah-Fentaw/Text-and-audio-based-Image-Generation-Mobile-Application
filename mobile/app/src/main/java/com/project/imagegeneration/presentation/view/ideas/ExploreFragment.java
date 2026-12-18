package com.project.imagegeneration.presentation.view.ideas;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;
import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentExploreBinding;
import com.project.imagegeneration.domain.model.Idea;
import com.project.imagegeneration.domain.model.PublicImage;
import com.project.imagegeneration.domain.model.Theme;
import com.project.imagegeneration.domain.repository.FeedRepository;
import com.project.imagegeneration.presentation.adapter.FeedAdapter;
import com.project.imagegeneration.presentation.adapter.IdeaAdapter;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.view.explore.PublicImageFragment;
import com.project.imagegeneration.presentation.viewmodel.FeedViewModel;
import com.project.imagegeneration.presentation.viewmodel.IdeasViewModel;
import com.project.imagegeneration.util.ServiceLocator;

import java.util.List;

/**
 * What people make: images they shared, with the prompts that made them, newest or most loved
 * first, and the ones the user gave a heart. The last chip has ideas to start from.
 */
public class ExploreFragment extends Fragment {

    /** Wait this long after the last key before searching the server */
    private static final long SEARCH_DELAY_MS = 450;
    /** Load the next page this many images before the end */
    private static final int LOAD_AHEAD = 8;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable search = this::searchFeed;

    private FragmentExploreBinding binding;
    private Navigator navigator;
    private FeedViewModel feed;
    private IdeasViewModel ideas;
    private FeedAdapter feedAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentExploreBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        navigator = Navigator.from(this);
        feed = new ViewModelProvider(this).get(FeedViewModel.class);
        ideas = new ViewModelProvider(this).get(IdeasViewModel.class);
        Ui.padTop(binding.top);
        binding.btnMenu.setOnClickListener(v -> navigator.openDrawer());
        binding.btnSaved.setOnClickListener(v -> navigator.open(new SavedIdeasFragment()));

        setUpModes();
        setUpFeed();
        setUpIdeas();
        setUpSearch();
        showMode();
        getParentFragmentManager().setFragmentResultListener(PublicImageFragment.RESULT_REPORTED,
                getViewLifecycleOwner(), (key, result) -> feed.remove(result.getString(PublicImageFragment.RESULT_ID, "")));
    }

    // Latest, Top, Liked or Ideas

    private void setUpModes() {
        addMode(R.string.feed_latest, FeedRepository.Sort.NEW);
        addMode(R.string.feed_top, FeedRepository.Sort.TOP);
        addMode(R.string.feed_liked, FeedRepository.Sort.LIKED);
        addMode(R.string.feed_ideas, null);
    }

    /** @param sort null for ideas */
    private void addMode(@StringRes int label, @Nullable FeedRepository.Sort sort) {
        Chip chip = (Chip) LayoutInflater.from(requireContext()).inflate(R.layout.view_chip, binding.modes, false);
        chip.setId(View.generateViewId());
        chip.setText(label);
        chip.setChecked(sort == null ? feed.isShowingIdeas() : !feed.isShowingIdeas() && feed.getSort() == sort);
        chip.setOnCheckedChangeListener((button, checked) -> {
            if (!checked) {
                return;
            }
            feed.setShowingIdeas(sort == null);
            if (sort != null) {
                binding.feed.scrollToPosition(0);
                feed.setSort(sort);
            }
            showMode();
        });
        binding.modes.addView(chip);
    }

    private void showMode() {
        boolean showingIdeas = feed.isShowingIdeas();
        Ui.show(binding.themesRow, showingIdeas);
        binding.subtitle.setText(showingIdeas ? R.string.explore_ideas_subtitle : R.string.explore_subtitle);
        binding.searchBox.search.setHint(showingIdeas ? R.string.search_hint : R.string.search_prompts_hint);
        binding.refresh.setEnabled(!showingIdeas);
        if (showingIdeas) {
            binding.refresh.setRefreshing(false);
            showIdeas(ideas.getResults().getValue());
        } else {
            feed.loadIfNeeded();
            showFeed();
        }
    }

    // Images people shared

    private void setUpFeed() {
        feedAdapter = new FeedAdapter((image, card) -> open(image));
        StaggeredGridLayoutManager layout = new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL);
        layout.setGapStrategy(StaggeredGridLayoutManager.GAP_HANDLING_MOVE_ITEMS_BETWEEN_SPANS);
        binding.feed.setLayoutManager(layout);
        binding.feed.setAdapter(feedAdapter);
        binding.feed.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy <= 0 || !feed.hasMore()) {
                    return;
                }
                int last = 0;
                for (int position : layout.findLastVisibleItemPositions(null)) {
                    last = Math.max(last, position);
                }
                if (last >= feedAdapter.getItemCount() - LOAD_AHEAD) {
                    feed.loadMore();
                }
            }
        });

        binding.refresh.setColorSchemeColors(ContextCompat.getColor(requireContext(), R.color.accent));
        binding.refresh.setProgressBackgroundColorSchemeColor(
                ContextCompat.getColor(requireContext(), R.color.surface_raised));
        binding.refresh.setOnRefreshListener(feed::refresh);

        feed.getImages().observe(getViewLifecycleOwner(), images -> {
            feedAdapter.setImages(images);
            showFeed();
        });
        feed.getState().observe(getViewLifecycleOwner(), state -> {
            showFeed();
            List<PublicImage> shown = feed.getImages().getValue();
            if (state.getStatus() == UiState.Status.ERROR && shown != null && !shown.isEmpty()) {
                // The images already shown stay; the problem is said once
                Ui.message(binding.getRoot(), state.getErrorMessage(), Snackbar.LENGTH_LONG).show();
                feed.errorShown();
            }
        });
        feed.isLoadingMore().observe(getViewLifecycleOwner(), feedAdapter::setLoadingMore);
        ServiceLocator.library().getFavorites().observe(getViewLifecycleOwner(), feedAdapter::setFavorites);
    }

    private void showFeed() {
        if (binding == null || feed.isShowingIdeas()) {
            return;
        }
        UiState<Void> state = feed.getState().getValue();
        UiState.Status status = state != null ? state.getStatus() : UiState.Status.IDLE;
        List<PublicImage> images = feed.getImages().getValue();
        boolean empty = images == null || images.isEmpty();
        binding.refresh.setRefreshing(status == UiState.Status.LOADING);
        Ui.show(binding.grid, false);
        Ui.show(binding.feed, !empty);
        boolean showEmpty = empty && (status == UiState.Status.ERROR || status == UiState.Status.SUCCESS);
        Ui.show(binding.emptyScroll, showEmpty);
        Ui.show(binding.empty.getRoot(), showEmpty);
        if (showEmpty) {
            showFeedEmpty(status == UiState.Status.ERROR ? state.getErrorMessage() : null);
        }
    }

    private void showFeedEmpty(@Nullable String error) {
        String query = feed.getQuery();
        if (error != null) {
            Ui.setUpEmpty(binding.empty, R.string.feed_error_title, R.string.feed_error_title, R.string.retry,
                    feed::refresh);
            binding.empty.emptyMessage.setText(error);
            binding.empty.emptyIcon.setImageResource(R.drawable.ic_cloud_off);
        } else if (!query.isEmpty()) {
            Ui.setUpEmpty(binding.empty, R.string.feed_no_match_title, R.string.feed_no_match_message,
                    R.string.create_it, () -> navigator.openTyping(query, null));
            binding.empty.emptyIcon.setImageResource(R.drawable.ic_search);
        } else if (feed.getSort() == FeedRepository.Sort.LIKED) {
            Ui.setUpEmpty(binding.empty, R.string.feed_liked_empty_title, R.string.feed_liked_empty_message,
                    R.string.feed_see_latest, () -> ((Chip) binding.modes.getChildAt(0)).setChecked(true));
            binding.empty.emptyIcon.setImageResource(R.drawable.ic_heart_outline);
        } else {
            Ui.setUpEmpty(binding.empty, R.string.feed_empty_title, R.string.feed_empty_message,
                    R.string.nav_create, () -> navigator.openTyping(null, null));
            binding.empty.emptyIcon.setImageResource(R.drawable.ic_public);
        }
        Ui.show(binding.empty.emptyAction, true);
    }

    private void open(PublicImage image) {
        Ui.hideKeyboard(requireActivity(), binding.searchBox.search);
        navigator.open(PublicImageFragment.newInstance(image.getId()));
    }

    // Ideas to start from

    private void setUpIdeas() {
        IdeaAdapter adapter = new IdeaAdapter(idea -> navigator.open(IdeaFragment.newInstance(idea.getId())));
        binding.grid.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.grid.setAdapter(adapter);

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (Theme theme : Theme.values()) {
            Chip chip = (Chip) inflater.inflate(R.layout.view_chip, binding.themes, false);
            chip.setId(View.generateViewId());
            chip.setText(theme.label);
            chip.setChecked(theme == ideas.getTheme());
            chip.setOnCheckedChangeListener((button, checked) -> {
                if (checked) {
                    ideas.setTheme(theme);
                    binding.grid.scheduleLayoutAnimation();
                }
            });
            binding.themes.addView(chip);
        }
        ideas.getResults().observe(getViewLifecycleOwner(), results -> {
            adapter.setIdeas(results);
            showIdeas(results);
        });
    }

    private void showIdeas(@Nullable List<Idea> results) {
        if (binding == null || !feed.isShowingIdeas()) {
            return;
        }
        boolean empty = results == null || results.isEmpty();
        Ui.show(binding.feed, false);
        Ui.show(binding.grid, !empty);
        Ui.show(binding.emptyScroll, empty);
        Ui.show(binding.empty.getRoot(), empty);
        if (empty) {
            Ui.setUpEmpty(binding.empty, R.string.explore_empty_title, R.string.explore_empty_message,
                    R.string.create_it, () -> navigator.openTyping(ideas.getQuery().trim(), null));
            binding.empty.emptyIcon.setImageResource(R.drawable.ic_search);
            // Nothing to make from an empty search
            Ui.show(binding.empty.emptyAction, !ideas.getQuery().trim().isEmpty());
        }
    }

    // Search: ideas at once, prompts on the server after a pause

    private void setUpSearch() {
        binding.searchBox.search.setText(feed.getQuery());
        binding.searchBox.search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                ideas.setQuery(text.toString());
                handler.removeCallbacks(search);
                handler.postDelayed(search, SEARCH_DELAY_MS);
            }
        });
        Ui.onDone(binding.searchBox.search, () -> {
            handler.removeCallbacks(search);
            searchFeed();
            Ui.hideKeyboard(requireActivity(), binding.searchBox.search);
        });
    }

    private void searchFeed() {
        if (binding != null) {
            feed.setQuery(String.valueOf(binding.searchBox.search.getText()));
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacks(search);
        binding = null;
    }
}
