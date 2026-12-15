package com.project.imagegeneration.presentation.view.creations;

import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.project.imagegeneration.R;
import com.project.imagegeneration.data.media.ImageExporter;
import com.project.imagegeneration.data.media.ImageFiles;
import com.project.imagegeneration.databinding.FragmentGalleryBinding;
import com.project.imagegeneration.domain.model.GenerationRequest;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.presentation.adapter.CreationAdapter;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.presentation.view.Motion;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.viewmodel.HistoryViewModel;
import com.project.imagegeneration.presentation.viewmodel.ImageGenerationViewModel;
import com.project.imagegeneration.util.ServiceLocator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Every image the user made, newest first, with filters and search. */
public class GalleryFragment extends Fragment {

    public static final int FILTER_ALL = 0;
    public static final int FILTER_FAVORITES = 1;
    public static final int FILTER_VOICE = 2;
    public static final int FILTER_TYPED = 3;

    private static final String ARG_FILTER = "filter";
    private static final String ARG_ON_TOP = "on_top";
    private static final String STATE_CHOSEN = "chosen";
    private static final int[] FILTER_LABELS = {R.string.filter_all, R.string.filter_favorites,
            R.string.filter_voice, R.string.filter_typed};

    private FragmentGalleryBinding binding;
    private HistoryViewModel viewModel;
    private ImageGenerationViewModel generation;
    private Navigator navigator;
    private CreationAdapter adapter;
    private final Chip[] filterChips = new Chip[FILTER_LABELS.length];
    private List<HistoryItem> creations = Collections.emptyList();
    private Set<String> favorites = Collections.emptySet();
    private List<HistoryItem> shown = Collections.emptyList();
    /** Images chosen to share, favorite or delete together */
    private final LinkedHashSet<String> chosen = new LinkedHashSet<>();
    private OnBackPressedCallback stopChoosing;

    /** The gallery opened on top of another screen, with a back button and a filter already chosen. */
    public static GalleryFragment showing(int filter) {
        Bundle args = new Bundle();
        args.putInt(ARG_FILTER, filter);
        args.putBoolean(ARG_ON_TOP, true);
        GalleryFragment fragment = new GalleryFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentGalleryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        navigator = Navigator.from(this);
        viewModel = new ViewModelProvider(this).get(HistoryViewModel.class);
        generation = new ViewModelProvider(requireActivity()).get(ImageGenerationViewModel.class);
        Bundle args = getArguments();
        if (viewModel.getFilter() < 0) {
            viewModel.setFilter(args != null ? args.getInt(ARG_FILTER, FILTER_ALL) : FILTER_ALL);
        }
        Ui.padTop(binding.top);
        boolean onTop = args != null && args.getBoolean(ARG_ON_TOP);
        Ui.show(binding.btnBack, onTop);
        // On its own tab the gallery opens the side menu instead
        Ui.show(binding.btnMenu, !onTop);
        binding.btnMenu.setOnClickListener(v -> Navigator.from(this).openDrawer());
        binding.btnBack.setOnClickListener(v -> requireActivity().getOnBackPressedDispatcher().onBackPressed());

        setUpGrid();
        setUpFilters();
        setUpSearch();
        setUpChoosing(savedInstanceState);
        // Coming back from an image, wait for the cards so it can shrink back into its own
        Motion.waitForList(this, binding.grid);

        binding.refresh.setColorSchemeColors(ContextCompat.getColor(requireContext(), R.color.accent));
        binding.refresh.setProgressBackgroundColorSchemeColor(ContextCompat.getColor(requireContext(), R.color.surface_raised));
        binding.refresh.setOnRefreshListener(viewModel::refresh);
        viewModel.getRefreshState().observe(getViewLifecycleOwner(), state -> {
            // The first refresh is quiet; a pull shows its own spinner
            if (state.getStatus() != UiState.Status.LOADING) {
                binding.refresh.setRefreshing(false);
                Ui.fade(binding.offline, state.getStatus() == UiState.Status.ERROR);
            }
        });
        viewModel.getCreations().observe(getViewLifecycleOwner(), list -> {
            creations = list;
            update();
        });
        ServiceLocator.library().getFavorites().observe(getViewLifecycleOwner(), set -> {
            favorites = set;
            adapter.setFavorites(set);
            update();
        });
        generation.getState().observe(getViewLifecycleOwner(), state -> update());

        if (savedInstanceState == null) {
            viewModel.refresh();
        }
    }

    private void setUpGrid() {
        adapter = new CreationAdapter(false, (item, card) -> navigator.openCreation(item.getId(), card),
                () -> navigator.selectTab(Navigator.Tab.CREATE));
        adapter.setOnSelect(this::toggleChosen);
        StaggeredGridLayoutManager layout = new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL);
        layout.setGapStrategy(StaggeredGridLayoutManager.GAP_HANDLING_MOVE_ITEMS_BETWEEN_SPANS);
        binding.grid.setLayoutManager(layout);
        binding.grid.setAdapter(adapter);
    }

    private void setUpFilters() {
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (int i = 0; i < FILTER_LABELS.length; i++) {
            Chip chip = (Chip) inflater.inflate(R.layout.view_chip, binding.filters, false);
            chip.setId(View.generateViewId());
            chip.setText(FILTER_LABELS[i]);
            int filter = i;
            chip.setChecked(viewModel.getFilter() == filter);
            chip.setOnCheckedChangeListener((button, checked) -> {
                if (checked) {
                    viewModel.setFilter(filter);
                    update();
                    binding.grid.scrollToPosition(0);
                }
            });
            if (i == FILTER_FAVORITES) {
                chip.setChipIconResource(R.drawable.ic_heart);
                chip.setChipIconVisible(true);
                chip.setChipIconSize(Ui.dp(requireContext(), 16));
            } else if (i == FILTER_VOICE) {
                chip.setChipIconResource(R.drawable.ic_mic);
                chip.setChipIconVisible(true);
                chip.setChipIconSize(Ui.dp(requireContext(), 16));
            }
            filterChips[i] = chip;
            binding.filters.addView(chip);
        }
    }

    private void setUpSearch() {
        binding.searchBox.search.setHint(R.string.search_gallery_hint);
        binding.searchBox.search.setText(viewModel.getQuery());
        Ui.show(binding.searchBox.getRoot(), viewModel.isSearching());
        binding.searchBox.search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                viewModel.setQuery(text.toString());
                update();
            }
        });
        Ui.onDone(binding.searchBox.search, () -> Ui.hideKeyboard(requireActivity(), binding.searchBox.search));
        binding.btnSearch.setOnClickListener(v -> {
            boolean open = !viewModel.isSearching();
            viewModel.setSearching(open);
            Ui.fade(binding.searchBox.getRoot(), open);
            binding.btnSearch.setImageResource(open ? R.drawable.ic_close : R.drawable.ic_search);
            if (open) {
                Ui.startTyping(requireActivity(), binding.searchBox.search);
            } else {
                binding.searchBox.search.setText("");
                Ui.hideKeyboard(requireActivity(), binding.searchBox.search);
            }
        });
        binding.btnSearch.setImageResource(viewModel.isSearching() ? R.drawable.ic_close : R.drawable.ic_search);
    }

    private void update() {
        if (binding == null || adapter == null) {
            return;
        }
        int filter = viewModel.getFilter();
        String query = viewModel.getQuery().trim().toLowerCase(Locale.ROOT);
        List<HistoryItem> shown = new ArrayList<>();
        for (HistoryItem item : creations) {
            if (matches(item, filter, query)) {
                shown.add(item);
            }
        }
        adapter.setItems(shown);
        this.shown = shown;
        // Images that went away can't stay chosen
        Set<String> ids = new HashSet<>();
        for (HistoryItem item : creations) {
            ids.add(item.getId());
        }
        if (chosen.retainAll(ids)) {
            showChosen();
        }

        // The image being made is shown first while nothing narrows the list
        GenerationRequest running = generation.getRunning();
        boolean showPending = running != null && filter == FILTER_ALL && query.isEmpty();
        adapter.setPending(showPending ? running.getRatio() : null);

        binding.count.setText(getResources().getQuantityString(R.plurals.image_count, creations.size(), creations.size()));
        boolean empty = shown.isEmpty() && !showPending;
        Ui.show(binding.emptyScroll, empty);
        Ui.show(binding.empty.getRoot(), empty);
        Ui.show(binding.grid, !empty);
        if (empty) {
            showEmpty(filter, query);
        }
    }

    private boolean matches(HistoryItem item, int filter, String query) {
        switch (filter) {
            case FILTER_FAVORITES:
                if (!favorites.contains(item.getId())) {
                    return false;
                }
                break;
            case FILTER_VOICE:
                if (!item.isFromVoice()) {
                    return false;
                }
                break;
            case FILTER_TYPED:
                if (item.isFromVoice()) {
                    return false;
                }
                break;
            default:
                break;
        }
        if (query.isEmpty()) {
            return true;
        }
        String text = item.getPromptText().toLowerCase(Locale.ROOT);
        for (String word : query.split("\\s+")) {
            if (!text.contains(word)) {
                return false;
            }
        }
        return true;
    }

    private void showEmpty(int filter, String query) {
        if (creations.isEmpty()) {
            empty(R.string.gallery_empty_title, R.string.gallery_empty_message, R.string.create_first,
                    R.drawable.ic_image, () -> navigator.openTyping(null, null));
        } else if (filter == FILTER_FAVORITES && query.isEmpty()) {
            empty(R.string.gallery_no_favorites_title, R.string.gallery_no_favorites_message, R.string.filter_all,
                    R.drawable.ic_heart, () -> filterChips[FILTER_ALL].setChecked(true));
        } else {
            empty(R.string.gallery_no_match_title, R.string.gallery_no_match_message, R.string.filter_all,
                    R.drawable.ic_search, () -> {
                        binding.searchBox.search.setText("");
                        filterChips[FILTER_ALL].setChecked(true);
                    });
        }
    }

    private void setUpChoosing(@Nullable Bundle savedInstanceState) {
        Ui.padTop(binding.selectBar);
        stopChoosing = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                clearChosen();
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), stopChoosing);
        binding.btnSelectClose.setOnClickListener(v -> clearChosen());
        binding.btnSelectAll.setOnClickListener(v -> {
            for (HistoryItem item : shown) {
                chosen.add(item.getId());
            }
            showChosen();
        });
        binding.btnSelectShare.setOnClickListener(v -> shareChosen());
        binding.btnSelectFavorite.setOnClickListener(v -> favoriteChosen());
        binding.btnSelectDelete.setOnClickListener(v -> deleteChosen());
        if (savedInstanceState != null) {
            ArrayList<String> ids = savedInstanceState.getStringArrayList(STATE_CHOSEN);
            if (ids != null) {
                chosen.addAll(ids);
            }
        }
        showChosen();
    }

    private void toggleChosen(HistoryItem item) {
        if (!chosen.remove(item.getId())) {
            chosen.add(item.getId());
        }
        showChosen();
    }

    private void clearChosen() {
        chosen.clear();
        showChosen();
    }

    private void showChosen() {
        if (binding == null || adapter == null) {
            return;
        }
        boolean choosing = !chosen.isEmpty();
        adapter.setSelected(new HashSet<>(chosen));
        if (choosing != (binding.selectBar.getVisibility() == View.VISIBLE)) {
            Ui.fade(binding.selectBar, choosing);
            Ui.show(binding.top, !choosing);
        }
        binding.selectCount.setText(getResources().getQuantityString(R.plurals.selected_count, chosen.size(), chosen.size()));
        boolean allFavorite = choosing && favorites.containsAll(chosen);
        binding.btnSelectFavorite.setImageResource(allFavorite ? R.drawable.ic_heart : R.drawable.ic_heart_outline);
        binding.btnSelectFavorite.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(),
                allFavorite ? R.color.accent : R.color.text_primary)));
        binding.btnSelectFavorite.setContentDescription(getString(allFavorite ? R.string.remove_favorite : R.string.add_favorite));
        stopChoosing.setEnabled(choosing);
        binding.refresh.setEnabled(!choosing);
    }

    private List<HistoryItem> chosenItems() {
        List<HistoryItem> items = new ArrayList<>();
        for (HistoryItem item : creations) {
            if (chosen.contains(item.getId())) {
                items.add(item);
            }
        }
        return items;
    }

    /** All of them become favorites, or, when they all are, none of them. */
    private void favoriteChosen() {
        boolean allFavorite = favorites.containsAll(chosen);
        for (String id : new ArrayList<>(chosen)) {
            if (allFavorite || !favorites.contains(id)) {
                ServiceLocator.library().toggleFavorite(id);
            }
        }
        Ui.haptic(binding.btnSelectFavorite);
        clearChosen();
    }

    private void deleteChosen() {
        List<HistoryItem> items = chosenItems();
        if (items.isEmpty()) {
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getResources().getQuantityString(R.plurals.delete_selected_title, items.size(), items.size()))
                .setMessage(R.string.delete_selected_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    for (HistoryItem item : items) {
                        ServiceLocator.images().deleteGeneration(item.getId());
                        ServiceLocator.library().removeCreation(item.getId());
                    }
                    clearChosen();
                    if (binding != null) {
                        Ui.message(binding.getRoot(), getResources().getQuantityString(
                                R.plurals.deleted_count, items.size(), items.size()), Snackbar.LENGTH_LONG).show();
                    }
                })
                .show();
    }

    /** Gets every chosen image ready, then opens one share sheet for all of them. */
    private void shareChosen() {
        List<HistoryItem> items = chosenItems();
        if (items.isEmpty()) {
            return;
        }
        Context app = requireContext().getApplicationContext();
        ArrayList<Uri> uris = new ArrayList<>();
        int[] left = {items.size()};
        Ui.message(binding.getRoot(), R.string.images_preparing, Snackbar.LENGTH_SHORT).show();
        for (int i = 0; i < items.size(); i++) {
            Uri[] one = new Uri[1];
            String name = "media_hub_" + (i + 1);
            ImageFiles.withFile(app, items.get(i).getImageUrl(),
                    file -> one[0] = ImageExporter.prepareForSharing(app, file, name),
                    success -> {
                        if (success && one[0] != null) {
                            uris.add(one[0]);
                        }
                        if (--left[0] == 0) {
                            openShareSheet(uris);
                        }
                    });
        }
    }

    private void openShareSheet(ArrayList<Uri> uris) {
        if (binding == null) {
            return;
        }
        if (uris.isEmpty()) {
            Ui.message(binding.getRoot(), R.string.image_failed, Snackbar.LENGTH_LONG).show();
            return;
        }
        Intent intent = new Intent(uris.size() == 1 ? Intent.ACTION_SEND : Intent.ACTION_SEND_MULTIPLE)
                .setType("image/*")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        if (uris.size() == 1) {
            intent.putExtra(Intent.EXTRA_STREAM, uris.get(0));
        } else {
            intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
        }
        ClipData clip = ClipData.newRawUri(null, uris.get(0));
        for (int i = 1; i < uris.size(); i++) {
            clip.addItem(new ClipData.Item(uris.get(i)));
        }
        intent.setClipData(clip);
        startActivity(Intent.createChooser(intent, getString(R.string.share_image)));
        clearChosen();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putStringArrayList(STATE_CHOSEN, new ArrayList<>(chosen));
    }

    private void empty(@StringRes int title, @StringRes int message, @StringRes int action, int icon, Runnable onAction) {
        Ui.setUpEmpty(binding.empty, title, message, action, onAction);
        binding.empty.emptyIcon.setImageResource(icon);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        adapter = null;
    }
}
