package media.mint.app.presentation.view.activity;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import media.mint.app.R;
import media.mint.app.databinding.FragmentActivityBinding;
import media.mint.app.domain.model.Activity;
import media.mint.app.presentation.adapter.ActivityAdapter;
import media.mint.app.presentation.state.UiState;
import media.mint.app.presentation.view.Navigator;
import media.mint.app.presentation.view.Ui;
import media.mint.app.presentation.view.explore.CreatorFragment;
import media.mint.app.presentation.view.explore.PublicImageFragment;
import media.mint.app.presentation.viewmodel.ActivityViewModel;
import media.mint.app.presentation.widget.LoadingOverlay;

import java.util.List;

/** Who gave the user's images a heart, newest first. Tapping one opens the image; the avatar opens the person. */
public class ActivityFragment extends Fragment {

    /** Start loading the next page this many rows before the end */
    private static final int LOAD_AHEAD = 6;

    private FragmentActivityBinding binding;
    private LoadingOverlay loading;
    private ActivityViewModel activity;
    private ActivityAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentActivityBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Navigator navigator = Navigator.from(this);
        Ui.setUpHeader(this, binding.header, R.string.activity_title);

        activity = new ViewModelProvider(this).get(ActivityViewModel.class);
        adapter = new ActivityAdapter(
                item -> navigator.open(PublicImageFragment.newInstance(item.getImageId())),
                item -> navigator.open(CreatorFragment.newInstance(item.getBy().getId(), item.getBy().getName())),
                activity.getSeenBefore());
        LinearLayoutManager layout = new LinearLayoutManager(requireContext());
        binding.list.setLayoutManager(layout);
        binding.list.setAdapter(adapter);
        binding.list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy > 0 && activity.hasMore()
                        && layout.findLastVisibleItemPosition() >= adapter.getItemCount() - LOAD_AHEAD) {
                    activity.loadMore();
                }
            }
        });
        loading = LoadingOverlay.attach(this);
        Ui.setUpRefresh(binding.refresh, binding.list, loading, activity::refresh);

        activity.getItems().observe(getViewLifecycleOwner(), items -> {
            adapter.submitList(items);
            update();
        });
        activity.getState().observe(getViewLifecycleOwner(), state -> {
            List<Activity> shown = activity.getItems().getValue();
            loading.setLoading(state.getStatus() == UiState.Status.LOADING, shown == null || shown.isEmpty(),
                    R.string.loading_activity);
            if (state.getStatus() == UiState.Status.ERROR && shown != null && !shown.isEmpty()) {
                Ui.message(binding.getRoot(), state.getErrorMessage(), Snackbar.LENGTH_LONG).show();
                activity.errorShown();
            }
            update();
        });
        activity.loadIfNeeded();
        Ui.onReconnect(getViewLifecycleOwner(), activity::reloadIfFailed);
    }

    private void update() {
        if (binding == null) {
            return;
        }
        List<Activity> items = activity.getItems().getValue();
        UiState<Void> state = activity.getState().getValue();
        boolean none = items == null || items.isEmpty();
        boolean failed = state != null && state.getStatus() == UiState.Status.ERROR;
        boolean loaded = state != null && state.getStatus() == UiState.Status.SUCCESS;
        Ui.show(binding.list, !none);
        Ui.show(binding.empty.getRoot(), none && (failed || loaded));
        if (none && failed) {
            Ui.showLoadError(binding.empty, state.getErrorMessage(), activity::refresh);
        } else if (none && loaded) {
            Ui.setUpEmpty(binding.empty, R.string.activity_empty_title, R.string.activity_empty_message,
                    R.string.open_gallery, () -> Navigator.from(this).selectTab(Navigator.Tab.GALLERY));
            binding.empty.emptyIcon.setImageResource(R.drawable.ic_heart_outline);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
