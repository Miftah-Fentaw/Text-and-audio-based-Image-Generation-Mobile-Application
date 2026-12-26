package media.mint.app.presentation.view.create;

import android.graphics.Rect;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;

import androidx.activity.ComponentDialog;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import media.mint.app.R;
import media.mint.app.databinding.DialogModelTreeBinding;
import media.mint.app.domain.model.AiModel;
import media.mint.app.domain.model.ModelCatalog;
import media.mint.app.presentation.state.UiState;
import media.mint.app.presentation.view.Navigator;
import media.mint.app.presentation.view.Ui;
import media.mint.app.presentation.view.models.ModelsFragment;
import media.mint.app.presentation.viewmodel.ImageGenerationViewModel;
import media.mint.app.presentation.widget.LoadingOverlay;
import media.mint.app.presentation.widget.ModelTreeView;

import java.util.ArrayList;
import java.util.List;

/**
 * Picks the model that makes the next image. The models drop out of the model button on Create as
 * bubbles on strings, and go back into it when one is picked. The button here lies exactly over
 * the one on Create, so it looks like the same one.
 */
public class ModelTreeDialog extends DialogFragment {

    public static final String TAG = "models";

    private static final String ARG_BUTTON_TOP = "button_top";
    /** The picked bubble turns lime for this long before everything goes back up */
    private static final long SHOW_CHOICE_MS = 160;

    private DialogModelTreeBinding binding;
    private ImageGenerationViewModel generation;
    /** What the tree shows now, to tell a changed list from the same one loaded again */
    private List<String> shown = new ArrayList<>();
    private boolean leaving;
    private boolean moveIn;

    /** @param button the model button the bubbles come out of */
    public static ModelTreeDialog from(View button) {
        Rect place = new Rect();
        button.getGlobalVisibleRect(place);
        Bundle args = new Bundle();
        args.putInt(ARG_BUTTON_TOP, place.top);
        ModelTreeDialog dialog = new ModelTreeDialog();
        dialog.setArguments(args);
        return dialog;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(STYLE_NO_TITLE, R.style.Theme_Mint_ModelTree);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = DialogModelTreeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onStart() {
        super.onStart();
        Window window = getDialog() != null ? getDialog().getWindow() : null;
        if (window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            Ui.goEdgeToEdge(window, !Ui.isDarkTheme(requireContext()));
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        generation = new ViewModelProvider(requireActivity()).get(ImageGenerationViewModel.class);
        moveIn = savedInstanceState == null;
        ViewGroup.LayoutParams above = binding.top.getLayoutParams();
        above.height = requireArguments().getInt(ARG_BUTTON_TOP);
        binding.top.setLayoutParams(above);
        Ui.padBottom(binding.about);
        binding.btnClose.setOnClickListener(v -> leave());

        binding.button.getRoot().setOnClickListener(v -> leave());
        binding.button.getRoot().setContentDescription(getString(R.string.close));
        binding.tree.setOnClickListener(v -> leave());
        binding.tree.setListeners(this::pick, this::explain);
        binding.scroll.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener)
                (v, x, y, oldX, oldY) -> binding.tree.setScrolled(y));
        binding.btnRetry.setOnClickListener(v -> generation.loadModels());
        binding.info.setOnClickListener(v -> {
            Navigator navigator = Navigator.from(this);
            dismiss();
            navigator.open(new ModelsFragment());
        });
        ((ComponentDialog) requireDialog()).getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        leave();
                    }
                });

        showName(generation.getModel());
        if (moveIn && !Ui.animationsOff(requireContext())) {
            binding.scrim.setAlpha(0f);
            binding.scrim.animate().alpha(1f).setDuration(220).start();
            binding.top.setAlpha(0f);
            binding.top.animate().alpha(1f).setStartDelay(80).setDuration(220).start();
            float below = Ui.dp(requireContext(), 40);
            binding.about.setAlpha(0f);
            binding.about.setTranslationY(below);
            binding.about.animate().alpha(1f).translationY(0).setStartDelay(260).setDuration(280)
                    .setInterpolator(new DecelerateInterpolator(1.6f)).start();
            binding.button.arrow.animate().rotation(180f).setDuration(260).start();
        } else {
            binding.button.arrow.setRotation(180f);
        }

        LoadingOverlay overlay = LoadingOverlay.attach(this);
        generation.getModels().observe(getViewLifecycleOwner(), this::show);
        generation.getModelsState().observe(getViewLifecycleOwner(), state -> {
            boolean loading = state.getStatus() == UiState.Status.LOADING;
            boolean failed = state.getStatus() == UiState.Status.ERROR;
            ModelCatalog catalog = generation.getModels().getValue();
            boolean none = catalog == null || catalog.isEmpty();
            // With a list to show, loading it again stays out of the way
            overlay.setLoading(loading && none, none, R.string.loading_models);
            describe(generation.getModel());
            if (failed && !none) {
                binding.infoText.setText(getString(R.string.models_offline, state.getErrorMessage()));
            }
            Ui.show(binding.about, !none);
            Ui.show(binding.empty, none && !loading);
            binding.emptyText.setText(failed ? R.string.models_unreachable : R.string.models_none);
        });
        // The list may have changed on the server since it was last loaded
        generation.loadModels();
        Ui.onReconnect(getViewLifecycleOwner(), generation::reloadModelsIfFailed);
    }

    private void show(ModelCatalog catalog) {
        if (leaving) {
            return;
        }
        List<AiModel> models = catalog.getReadyFirst();
        List<String> keys = new ArrayList<>();
        for (AiModel model : models) {
            keys.add(model.getId() + model.isAvailable());
        }
        AiModel chosen = generation.getModel();
        showName(chosen);
        binding.count.setText(getString(R.string.models_count, catalog.getAvailableCount(), models.size()));
        if (keys.equals(shown)) {
            binding.tree.setChosen(chosen);
            return;
        }
        boolean first = shown.isEmpty();
        shown = keys;
        binding.tree.setModels(models, chosen);
        if (first && moveIn) {
            binding.tree.open();
        }
    }

    private void showName(@Nullable AiModel model) {
        binding.button.name.setText(model != null ? model.getName() : getString(R.string.model_default));
    }

    /** On the card at the bottom: who runs the chosen model, how fast it is and what it's good at. */
    private void describe(@Nullable AiModel model) {
        if (model == null) {
            binding.infoMark.setText("•");
            binding.infoName.setText(R.string.model_default);
            binding.infoText.setText(R.string.models_none_ready);
            return;
        }
        String speed = getString(model.getSpeedLabel());
        String meta = model.getProvider().isEmpty() ? speed
                : getString(R.string.model_meta, model.getProvider(), speed);
        showInfo(model, model.getDescription().isEmpty() ? meta
                : getString(R.string.model_with_note, meta, model.getDescription()));
    }

    /** Why a greyed out model can't be picked. */
    private void explain(AiModel model) {
        showInfo(model, model.getNeeds() != null
                ? getString(R.string.model_needs, model.getNeeds()) : getString(R.string.model_not_set_up));
    }

    private void showInfo(AiModel model, String text) {
        binding.infoMark.setText(ModelTreeView.markOf(model));
        binding.infoName.setText(model.getName());
        binding.infoText.setText(text);
    }

    private void pick(AiModel model) {
        if (leaving) {
            return;
        }
        Ui.haptic(binding.tree);
        generation.setModel(model);
        binding.tree.setChosen(model);
        describe(model);
        if (Ui.animationsOff(requireContext())) {
            leave();
            return;
        }
        leaving = true;
        // The new name comes up in the button while the bubbles go back into it
        binding.button.name.animate().alpha(0f).setDuration(80).withEndAction(() -> {
            if (binding != null) {
                showName(model);
                binding.button.name.animate().alpha(1f).setDuration(140).start();
            }
        }).start();
        binding.tree.postDelayed(this::reelIn, SHOW_CHOICE_MS);
    }

    private void leave() {
        if (!leaving) {
            leaving = true;
            reelIn();
        }
    }

    private void reelIn() {
        if (binding == null) {
            return;
        }
        long duration = binding.tree.close(this::dismissAllowingStateLoss);
        if (binding == null || duration == 0) {
            return;
        }
        binding.about.animate().alpha(0f).translationY(Ui.dp(requireContext(), 40)).setStartDelay(0)
                .setDuration(180).start();
        binding.button.arrow.animate().rotation(0f).setDuration(duration).start();
        long fade = Math.min(200, duration);
        binding.top.animate().alpha(0f).setStartDelay(duration - fade).setDuration(fade / 2).start();
        binding.scrim.animate().alpha(0f).setStartDelay(duration - fade).setDuration(fade).start();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
