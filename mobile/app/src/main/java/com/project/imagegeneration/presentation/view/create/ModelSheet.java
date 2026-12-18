package com.project.imagegeneration.presentation.view.create;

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
import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.SheetModelsBinding;
import com.project.imagegeneration.domain.model.AiModel;
import com.project.imagegeneration.domain.model.ModelCatalog;
import com.project.imagegeneration.presentation.adapter.ModelAdapter;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.viewmodel.ImageGenerationViewModel;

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

        generation.getModels().observe(getViewLifecycleOwner(), this::show);
        generation.getModelsState().observe(getViewLifecycleOwner(), state -> {
            boolean loading = state.getStatus() == UiState.Status.LOADING;
            Ui.show(binding.progress, loading);
            ModelCatalog catalog = generation.getModels().getValue();
            boolean none = catalog == null || catalog.isEmpty();
            if (state.getStatus() == UiState.Status.ERROR) {
                binding.subtitle.setText(none ? state.getErrorMessage()
                        : getString(R.string.models_offline, state.getErrorMessage()));
            } else {
                binding.subtitle.setText(R.string.models_subtitle);
            }
            Ui.show(binding.empty, none && !loading);
            binding.emptyText.setText(state.getStatus() == UiState.Status.ERROR
                    ? R.string.models_unreachable : R.string.models_none);
        });
        // The list may have changed on the server since it was last loaded
        generation.loadModels();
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
