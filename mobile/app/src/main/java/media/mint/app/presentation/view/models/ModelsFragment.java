package media.mint.app.presentation.view.models;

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
import media.mint.app.databinding.FragmentModelsBinding;
import media.mint.app.domain.model.AiModel;
import media.mint.app.domain.model.ModelCatalog;
import media.mint.app.presentation.adapter.ModelAdapter;
import media.mint.app.presentation.state.UiState;
import media.mint.app.presentation.view.Navigator;
import media.mint.app.presentation.view.Ui;
import media.mint.app.presentation.viewmodel.ImageGenerationViewModel;
import media.mint.app.presentation.widget.LoadingOverlay;

/**
 * Every model the server offers, with what each is good at, who runs it, how fast it is and the
 * shapes it makes. Tapping one makes it the model for the next images, as the picker in Create does.
 */
public class ModelsFragment extends Fragment {

    private FragmentModelsBinding binding;
    private LoadingOverlay loading;
    private ImageGenerationViewModel generation;
    private ModelAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentModelsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Ui.setUpHeader(this, binding.header, R.string.models_screen_title);
        generation = new ViewModelProvider(requireActivity()).get(ImageGenerationViewModel.class);
        adapter = new ModelAdapter(this::pick, true);
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setAdapter(adapter);
        loading = LoadingOverlay.attach(this);
        Ui.setUpRefresh(binding.refresh, binding.list, loading, generation::loadModels);

        generation.getModels().observe(getViewLifecycleOwner(), catalog -> update());
        generation.getChosenModel().observe(getViewLifecycleOwner(), model -> update());
        generation.getModelsState().observe(getViewLifecycleOwner(), state -> {
            ModelCatalog shown = generation.getModels().getValue();
            loading.setLoading(state.getStatus() == UiState.Status.LOADING, shown == null || shown.isEmpty(),
                    R.string.loading_models);
            update();
        });
        // The list may have changed on the server since it was last loaded
        generation.loadModels();
        Ui.onReconnect(getViewLifecycleOwner(), generation::reloadModelsIfFailed);
    }

    private void update() {
        if (binding == null) {
            return;
        }
        ModelCatalog catalog = generation.getModels().getValue();
        UiState<Void> state = generation.getModelsState().getValue();
        boolean none = catalog == null || catalog.isEmpty();
        boolean loading = state != null && state.getStatus() == UiState.Status.LOADING;
        boolean failed = state != null && state.getStatus() == UiState.Status.ERROR;

        if (!none) {
            adapter.setModels(catalog.getModels(), generation.getModel());
            int ready = catalog.getAvailableCount();
            String intro = ready == 0 ? getString(R.string.models_none_ready)
                    : getResources().getQuantityString(R.plurals.models_ready, catalog.getModels().size(), ready,
                    catalog.getModels().size());
            binding.intro.setText(failed ? getString(R.string.models_offline, state.getErrorMessage()) : intro);
        }
        Ui.show(binding.intro, !none);
        Ui.show(binding.list, !none);
        Ui.show(binding.empty.getRoot(), none && !loading);
        if (none && !loading) {
            Ui.setUpEmpty(binding.empty, R.string.models_empty_title,
                    failed ? R.string.models_unreachable : R.string.models_none, R.string.retry,
                    generation::loadModels);
            binding.empty.emptyIcon.setImageResource(failed ? R.drawable.ic_cloud_off : R.drawable.ic_model);
        }
    }

    private void pick(AiModel model) {
        generation.setModel(model);
        if (binding != null) {
            // The message may outlive this screen, so the action doesn't ask the screen for its activity
            Navigator navigator = Navigator.from(this);
            Ui.message(binding.getRoot(), getString(R.string.model_now_used, model.getName()), Snackbar.LENGTH_LONG)
                    .setAction(R.string.create_now, v -> navigator.selectTab(Navigator.Tab.CREATE))
                    .show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
