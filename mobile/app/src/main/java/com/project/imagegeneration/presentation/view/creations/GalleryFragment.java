package com.project.imagegeneration.presentation.view.creations;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;

import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentGalleryBinding;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.presentation.adapter.CreationAdapter;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.viewmodel.HistoryViewModel;

import java.util.List;

/** Every image the user has generated. */
public class GalleryFragment extends Fragment {

    private HistoryViewModel viewModel;
    private FragmentGalleryBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentGalleryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Navigator navigator = Navigator.from(this);
        Ui.setUpTabHeader(binding.header, R.string.nav_gallery);

        CreationAdapter adapter = new CreationAdapter(item -> navigator.open(CreationFragment.newInstance(item)));
        binding.recycler.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.recycler.setAdapter(adapter);
        Ui.setUpEmpty(binding.empty, R.string.gallery_empty_title, R.string.gallery_empty_message,
                R.string.create_image, () -> navigator.selectTab(Navigator.Tab.CREATE));

        viewModel = new ViewModelProvider(this).get(HistoryViewModel.class);
        viewModel.getCreations().observe(getViewLifecycleOwner(), items -> {
            adapter.setItems(items);
            updateState();
        });
        viewModel.getRefreshState().observe(getViewLifecycleOwner(), state -> updateState());
        if (viewModel.getRefreshState().getValue().getStatus() == UiState.Status.IDLE) {
            viewModel.refresh();
        }
    }

    private void updateState() {
        List<HistoryItem> items = viewModel.getCreations().getValue();
        UiState.Status refresh = viewModel.getRefreshState().getValue().getStatus();
        boolean loading = refresh == UiState.Status.LOADING;
        Ui.show(binding.progress, loading && items.isEmpty());
        Ui.show(binding.empty.getRoot(), !loading && items.isEmpty());
        Ui.show(binding.notice, refresh == UiState.Status.ERROR && !items.isEmpty());
        binding.notice.setText(R.string.gallery_offline);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
