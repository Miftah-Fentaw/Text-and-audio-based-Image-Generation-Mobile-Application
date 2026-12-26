package media.mint.app.presentation.view.create;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import media.mint.app.R;
import media.mint.app.databinding.SheetModelsBinding;
import media.mint.app.domain.model.AiModel;
import media.mint.app.domain.model.ModelCatalog;
import media.mint.app.presentation.adapter.ModelAdapter;
import media.mint.app.presentation.state.UiState;
import media.mint.app.presentation.view.Ui;
import media.mint.app.presentation.viewmodel.ImageGenerationViewModel;
import media.mint.app.presentation.widget.LoadingOverlay;

/** Picks the model that makes the next image, from the ones the server offers right now. */
public class ModelSheet extends BottomSheetDialogFragment {

    public static final String TAG = "models";

    private SheetModelsBinding binding;
    private ImageGenerationViewModel generation;
    private final ModelAdapter adapter = new ModelAdapter(this::pick, false);

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        dialog.getBehavior().setSkipCollapsed(true);
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = SheetModelsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        generation = new ViewModelProvider(requireActivity()).get(ImageGenerationViewModel.class);
        Ui.padBottom(binding.sheet);
        binding.list.setAdapter(adapter);
        binding.btnRetry.setOnClickListener(v -> generation.loadModels());
        LoadingOverlay overlay = LoadingOverlay.attach(this);

        generation.getModels().observe(getViewLifecycleOwner(), this::show);
        generation.getModelsState().observe(getViewLifecycleOwner(), state -> {
            boolean loading = state.getStatus() == UiState.Status.LOADING;
            ModelCatalog catalog = generation.getModels().getValue();
            boolean none = catalog == null || catalog.isEmpty();
            overlay.setLoading(loading, none, R.string.loading_models);
            if (state.getStatus() == UiState.Status.ERROR) {
                binding.subtitle.setText(none ? state.getErrorMessage()
                        : getString(R.string.models_offline, state.getErrorMessage()));
            } else {
                binding.subtitle.setText(catalog != null && !catalog.isEmpty() && !catalog.hasAvailable()
                        ? R.string.models_none_ready : R.string.models_subtitle);
            }
            Ui.show(binding.empty, none && !loading);
            binding.emptyText.setText(state.getStatus() == UiState.Status.ERROR
                    ? R.string.models_unreachable : R.string.models_none);
        });
        // The list may have changed on the server since it was last loaded
        generation.loadModels();
        Ui.onReconnect(getViewLifecycleOwner(), generation::reloadModelsIfFailed);
    }

    private void show(ModelCatalog catalog) {
        adapter.setModels(catalog.getModels(), generation.getModel());
        Ui.show(binding.list, !catalog.isEmpty());
    }

    private void pick(AiModel model) {
        generation.setModel(model);
        dismiss();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
