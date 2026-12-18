package com.project.imagegeneration.presentation.view.explore;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.google.android.material.snackbar.Snackbar;
import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentCreatorBinding;
import com.project.imagegeneration.databinding.ItemCreatorHeaderBinding;
import com.project.imagegeneration.domain.model.Creator;
import com.project.imagegeneration.domain.model.PublicImage;
import com.project.imagegeneration.domain.model.User;
import com.project.imagegeneration.domain.repository.ImageRepository;
import com.project.imagegeneration.presentation.adapter.FeedAdapter;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.viewmodel.FeedViewModel;
import com.project.imagegeneration.util.Dates;
import com.project.imagegeneration.util.ServiceLocator;

import java.util.List;

/** Someone who shares images: their name, their counts, and everything they shared, newest first. */
public class CreatorFragment extends Fragment {

    private static final String ARG_ID = "id";
    private static final String ARG_NAME = "name";
    private static final int LOAD_AHEAD = 8;

    private FragmentCreatorBinding binding;
    private FeedViewModel feed;
    private FeedAdapter images;
    private String userId;
    /** The user's own page, as others see it */
    private boolean mine;
    @Nullable
    private Creator creator;
    @Nullable
    private String problem;

    public static CreatorFragment newInstance(String userId, String name) {
        CreatorFragment fragment = new CreatorFragment();
        Bundle args = new Bundle();
        args.putString(ARG_ID, userId);
        args.putString(ARG_NAME, name);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCreatorBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Navigator navigator = Navigator.from(this);
        userId = requireArguments().getString(ARG_ID, "");
        User me = ServiceLocator.auth().getCurrentUser();
        mine = me != null && me.getId().equals(userId);
        String name = requireArguments().getString(ARG_NAME, "");
        Ui.setUpHeader(this, binding.header, R.string.creator);
        binding.header.title.setText(name);

        feed = new ViewModelProvider(this).get(FeedViewModel.class);
        feed.setUserId(userId);

        images = new FeedAdapter((image, card) -> navigator.open(PublicImageFragment.newInstance(image.getId())));
        images.setShowAuthors(false);
        images.setHeader(new Header(name));
        StaggeredGridLayoutManager layout = new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL);
        binding.list.setLayoutManager(layout);
        binding.list.setAdapter(images);
        binding.list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy <= 0 || !feed.hasMore()) {
                    return;
                }
                int last = 0;
                for (int position : layout.findLastVisibleItemPositions(null)) {
                    last = Math.max(last, position);
                }
                if (last >= images.getItemCount() - LOAD_AHEAD) {
                    feed.loadMore();
                }
            }
        });

        binding.refresh.setColorSchemeColors(ContextCompat.getColor(requireContext(), R.color.accent));
        binding.refresh.setProgressBackgroundColorSchemeColor(
                ContextCompat.getColor(requireContext(), R.color.surface_raised));
        binding.refresh.setOnRefreshListener(() -> {
            loadCreator();
            feed.refresh();
        });

        feed.getImages().observe(getViewLifecycleOwner(), list -> {
            images.setImages(list);
            images.updateHeader();
        });
        feed.getState().observe(getViewLifecycleOwner(), state -> {
            binding.refresh.setRefreshing(state.getStatus() == UiState.Status.LOADING);
            if (state.getStatus() == UiState.Status.ERROR) {
                problem = state.getErrorMessage();
                List<PublicImage> shown = feed.getImages().getValue();
                if (shown != null && !shown.isEmpty()) {
                    Ui.message(binding.getRoot(), state.getErrorMessage(), Snackbar.LENGTH_LONG).show();
                    feed.errorShown();
                }
            } else if (state.getStatus() == UiState.Status.SUCCESS) {
                problem = null;
            }
            images.updateHeader();
        });
        feed.isLoadingMore().observe(getViewLifecycleOwner(), images::setLoadingMore);
        ServiceLocator.library().getFavorites().observe(getViewLifecycleOwner(), images::setFavorites);

        loadCreator();
        feed.loadIfNeeded();
    }

    private void loadCreator() {
        ServiceLocator.feed().getCreator(userId, new ImageRepository.Callback<Creator>() {
            @Override
            public void onSuccess(Creator result) {
                creator = result;
                if (binding != null) {
                    binding.header.title.setText(result.getName());
                    images.updateHeader();
                }
            }

            @Override
            public void onError(String errorMessage) {
                if (binding != null && creator == null) {
                    problem = errorMessage;
                    images.updateHeader();
                }
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    /** The top of the list, across both columns: who they are and what they shared. */
    private class Header implements FeedAdapter.Header {

        private final String name;

        Header(String name) {
            this.name = name;
        }

        @Override
        public View create(ViewGroup parent) {
            return ItemCreatorHeaderBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false).getRoot();
        }

        @Override
        public void bind(View view) {
            ItemCreatorHeaderBinding item = ItemCreatorHeaderBinding.bind(view);
            User person = creator != null ? creator.asUser() : new User(userId, name, "");
            item.avatar.setUser(person);
            item.name.setText(person.getName());
            item.joined.setText(creator != null && creator.getJoinedAt() != null
                    ? getString(R.string.joined_on, Dates.toDisplay(creator.getJoinedAt())) : null);
            item.countShared.setText(creator != null ? String.valueOf(creator.getPublicImages()) : "–");
            item.countHearts.setText(creator != null ? String.valueOf(creator.getFavoritesReceived()) : "–");

            List<PublicImage> shown = feed.getImages().getValue();
            UiState<Void> state = feed.getState().getValue();
            boolean loaded = state != null && state.getStatus() == UiState.Status.SUCCESS;
            boolean none = shown == null || shown.isEmpty();
            if (none && problem != null) {
                item.nothing.setText(problem);
                Ui.show(item.nothing, true);
            } else {
                item.nothing.setText(mine ? R.string.creator_nothing_mine : R.string.creator_nothing);
                Ui.show(item.nothing, none && loaded);
            }
        }
    }
}
