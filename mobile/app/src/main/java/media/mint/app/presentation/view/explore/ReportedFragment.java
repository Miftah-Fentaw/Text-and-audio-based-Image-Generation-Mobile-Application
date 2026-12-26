package media.mint.app.presentation.view.explore;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.snackbar.Snackbar;
import media.mint.app.R;
import media.mint.app.databinding.FragmentReportedBinding;
import media.mint.app.domain.model.ReportedImage;
import media.mint.app.presentation.adapter.ReportedAdapter;
import media.mint.app.presentation.state.UiState;
import media.mint.app.presentation.view.Navigator;
import media.mint.app.presentation.view.Ui;
import media.mint.app.presentation.viewmodel.ReportedViewModel;
import media.mint.app.presentation.widget.LoadingOverlay;

import java.util.List;

/** The shared images the user reported. Explore hides them from the user until a report is taken back here. */
public class ReportedFragment extends Fragment {

    private FragmentReportedBinding binding;
    private LoadingOverlay loading;
    private ReportedViewModel reported;
    private ReportedAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentReportedBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Navigator navigator = Navigator.from(this);
        Ui.setUpHeader(this, binding.header, R.string.reported_title);
        binding.intro.setText(R.string.reported_intro);

        reported = new ViewModelProvider(this).get(ReportedViewModel.class);
        adapter = new ReportedAdapter(
                item -> navigator.open(PublicImageFragment.newInstance(item.getImage().getId())),
                this::showAgain);
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setAdapter(adapter);
        loading = LoadingOverlay.attach(this);
        Ui.setUpRefresh(binding.refresh, binding.list, loading, reported::refresh);

        reported.getItems().observe(getViewLifecycleOwner(), items -> {
            adapter.submitList(items);
            update();
        });
        reported.getState().observe(getViewLifecycleOwner(), state -> {
            List<ReportedImage> shown = reported.getItems().getValue();
            loading.setLoading(state.getStatus() == UiState.Status.LOADING, shown == null || shown.isEmpty(),
                    R.string.loading_reported);
            if (state.getStatus() == UiState.Status.ERROR && shown != null && !shown.isEmpty()) {
                Ui.message(binding.getRoot(), state.getErrorMessage(), Snackbar.LENGTH_LONG).show();
                reported.errorShown();
            }
            update();
        });
        reported.loadIfNeeded();
        Ui.onReconnect(getViewLifecycleOwner(), reported::reloadIfFailed);
    }

    private void showAgain(ReportedImage item) {
        String id = item.getImage().getId();
        adapter.setBusy(id, true);
        reported.showAgain(item, (shownAgain, message) -> {
            adapter.setBusy(id, false);
            if (binding != null) {
                Ui.message(binding.getRoot(), shownAgain ? getString(R.string.shown_again) : message,
                        Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void update() {
        if (binding == null) {
            return;
        }
        List<ReportedImage> items = reported.getItems().getValue();
        UiState<Void> state = reported.getState().getValue();
        boolean none = items == null || items.isEmpty();
        boolean failed = state != null && state.getStatus() == UiState.Status.ERROR;
        boolean loaded = state != null && state.getStatus() == UiState.Status.SUCCESS;
        Ui.show(binding.list, !none);
        Ui.show(binding.intro, !none);
        Ui.show(binding.empty.getRoot(), none && (failed || loaded));
        if (none && failed) {
            Ui.showLoadError(binding.empty, state.getErrorMessage(), reported::refresh);
        } else if (none && loaded) {
            Ui.setUpEmpty(binding.empty, R.string.reported_empty_title, R.string.reported_empty_message,
                    R.string.open_explore, () -> Navigator.from(this).selectTab(Navigator.Tab.EXPLORE));
            binding.empty.emptyIcon.setImageResource(R.drawable.ic_flag);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
