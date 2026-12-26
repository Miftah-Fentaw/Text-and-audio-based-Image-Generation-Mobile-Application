package media.mint.app.presentation.view.create;

import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;
import media.mint.app.R;
import media.mint.app.databinding.FragmentCreateBinding;
import media.mint.app.domain.model.AiModel;
import media.mint.app.domain.model.AspectRatio;
import media.mint.app.domain.model.GenerationRequest;
import media.mint.app.domain.model.HistoryItem;
import media.mint.app.domain.model.Idea;
import media.mint.app.domain.model.ImageStyle;
import media.mint.app.presentation.adapter.StyleAdapter;
import media.mint.app.presentation.state.UiState;
import media.mint.app.presentation.view.Navigator;
import media.mint.app.presentation.view.Rows;
import media.mint.app.presentation.view.Ui;
import media.mint.app.presentation.view.creations.CreationFragment;
import media.mint.app.presentation.view.prompts.PromptsFragment;
import media.mint.app.presentation.viewmodel.ImageGenerationViewModel;
import media.mint.app.util.Constants;
import media.mint.app.util.ServiceLocator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Write or say what to see, choose a style and a shape, and make the image. */
public class CreateFragment extends Fragment {

    public static final int START_NONE = 0;
    /** Opens the keyboard. */
    public static final int START_TYPING = 1;
    /** Starts listening. */
    public static final int START_SPEAKING = 2;

    private static final String ARG_START = "start";
    private static final String VOICE_SHEET = "voice";
    private static final int IDEA_CHIPS = 5;
    private static final long STEP_MS = 3500;
    private static final int[] STEPS = {R.string.creating_step_1, R.string.creating_step_2,
            R.string.creating_step_3, R.string.creating_step_4, R.string.creating_step_5};

    private FragmentCreateBinding binding;
    private ImageGenerationViewModel generation;
    private Navigator navigator;
    private StyleAdapter styleAdapter;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int shownStep = -1;
    private boolean moreOpen;

    public static CreateFragment newInstance(int start) {
        CreateFragment fragment = new CreateFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_START, start);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCreateBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        navigator = Navigator.from(this);
        generation = new ViewModelProvider(requireActivity()).get(ImageGenerationViewModel.class);
        Ui.padTop(binding.top);
        Ui.padTop(binding.creating);

        setUpPrompt();
        setUpStyles();
        setUpRatios();
        setUpIdeas();
        setUpMoreOptions();
        setUpModelAndSharing();
        setUpButtons();
        updateSummary();

        getChildFragmentManager().setFragmentResultListener(VoiceSheet.RESULT, getViewLifecycleOwner(),
                (key, result) -> onVoiceResult(result));
        generation.getState().observe(getViewLifecycleOwner(), this::render);

        if (savedInstanceState == null && !generation.isGenerating()) {
            int start = getArguments() != null ? getArguments().getInt(ARG_START, START_NONE) : START_NONE;
            if (start == START_SPEAKING) {
                view.post(this::openVoice);
            } else if (start == START_TYPING) {
                Ui.startTyping(requireActivity(), binding.etPrompt);
            }
        }
    }

    // The prompt

    private void setUpPrompt() {
        binding.etPrompt.setFilters(new InputFilter[]{new InputFilter.LengthFilter(Constants.MAX_PROMPT_LENGTH)});
        binding.etPrompt.setText(generation.getDraft());
        binding.etPrompt.setSelection(binding.etPrompt.length());
        binding.etPrompt.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                generation.editDraft(text.toString());
                updatePrompt();
            }
        });
        binding.etPrompt.setOnFocusChangeListener((v, focused) -> binding.promptCard.setBackgroundResource(
                focused ? R.drawable.bg_card_focused : R.drawable.bg_card_input));
        binding.btnClear.setOnClickListener(v -> {
            generation.setDraft("", false);
            binding.etPrompt.setText("");
            Ui.startTyping(requireActivity(), binding.etPrompt);
        });
        binding.btnSpeak.setOnClickListener(v -> openVoice());
        binding.btnBuilder.setOnClickListener(v -> {
            Ui.hideKeyboard(requireActivity(), binding.etPrompt);
            navigator.open(PromptBuilderFragment.newInstance(generation.getDraft()));
        });
        updatePrompt();
    }

    private void updatePrompt() {
        int length = binding.etPrompt.length();
        binding.counter.setText(getString(R.string.prompt_counter, length, Constants.MAX_PROMPT_LENGTH));
        binding.counter.setTextColor(ContextCompat.getColor(requireContext(),
                length >= Constants.MAX_PROMPT_LENGTH ? R.color.error : R.color.text_tertiary));
        binding.btnClear.setVisibility(length > 0 ? View.VISIBLE : View.INVISIBLE);
        Ui.show(binding.voiceTag, generation.isDraftFromVoice());
    }

    private void setPrompt(String prompt, @Nullable ImageStyle style) {
        generation.setDraft(prompt, false);
        binding.etPrompt.setText(prompt);
        binding.etPrompt.setSelection(binding.etPrompt.length());
        if (style != null) {
            chooseStyle(style);
        }
    }

    private void onVoiceResult(Bundle result) {
        if (result.getBoolean(VoiceSheet.RESULT_RECORDING_SENT)) {
            // The recording went to the server; the state shows the progress
            return;
        }
        String heard = result.getString(VoiceSheet.RESULT_TEXT);
        if (heard != null && !heard.trim().isEmpty()) {
            binding.etPrompt.setText(heard);
            generation.setDraft(heard, true);
            binding.etPrompt.setSelection(binding.etPrompt.length());
            updatePrompt();
            binding.scroll.smoothScrollTo(0, 0);
        }
    }

    private void openVoice() {
        if (binding == null || generation.isGenerating()
                || getChildFragmentManager().findFragmentByTag(VOICE_SHEET) != null) {
            return;
        }
        Ui.hideKeyboard(requireActivity(), binding.etPrompt);
        new VoiceSheet().show(getChildFragmentManager(), VOICE_SHEET);
    }

    // Ideas, style, shape and more

    private void setUpIdeas() {
        ServiceLocator.content().observe().observe(getViewLifecycleOwner(), content -> {
            showIdeaChips(content.getIdeas());
            styleAdapter.setStyles(content.getStyles());
            styleAdapter.setSelected(generation.getStyle());
        });
    }

    /** A few ideas from the server, picked at random, to start from. */
    private void showIdeaChips(List<Idea> all) {
        binding.ideaChips.removeAllViews();
        Ui.show(binding.ideaChips, !all.isEmpty());
        List<Idea> ideas = new ArrayList<>(all);
        Collections.shuffle(ideas);
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (Idea idea : ideas.subList(0, Math.min(IDEA_CHIPS, ideas.size()))) {
            Chip chip = (Chip) inflater.inflate(R.layout.view_chip, binding.ideaChips, false);
            chip.setText(idea.getTitle());
            chip.setCheckable(false);
            chip.setChipIconResource(R.drawable.ic_sparkle);
            chip.setChipIconVisible(true);
            chip.setChipIconSize(Ui.dp(requireContext(), 16));
            chip.setOnClickListener(v -> {
                Ui.haptic(v);
                useIdea(idea);
            });
            binding.ideaChips.addView(chip);
        }
    }

    /** The prompt, style and shape of an idea. */
    private void useIdea(Idea idea) {
        setPrompt(idea.getPrompt(), idea.getStyle());
        chooseRatio(idea.getAspectRatio());
    }

    private void setUpStyles() {
        styleAdapter = new StyleAdapter(this::chooseStyle);
        binding.styles.setAdapter(styleAdapter);
        styleAdapter.setStyles(ServiceLocator.content().getContent().getStyles());
        styleAdapter.setSelected(generation.getStyle());
        int position = ServiceLocator.content().getContent().getStyles().indexOf(generation.getStyle());
        if (position >= 0) {
            binding.styles.scrollToPosition(position);
        }
    }

    private void chooseStyle(ImageStyle style) {
        generation.setStyle(style);
        styleAdapter.setSelected(style);
        int position = ServiceLocator.content().getContent().getStyles().indexOf(style);
        if (position >= 0) {
            binding.styles.smoothScrollToPosition(position);
        }
        updateSummary();
    }

    /** Checks the shape's chip, which sets the shape. */
    private void chooseRatio(AspectRatio ratio) {
        AspectRatio[] ratios = AspectRatio.values();
        for (int i = 0; i < ratios.length && i < binding.ratioChips.getChildCount(); i++) {
            if (ratios[i] == ratio) {
                ((Chip) binding.ratioChips.getChildAt(i)).setChecked(true);
            }
        }
    }

    private void setUpRatios() {
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (AspectRatio ratio : AspectRatio.values()) {
            Chip chip = (Chip) inflater.inflate(R.layout.view_chip, binding.ratioChips, false);
            chip.setId(View.generateViewId());
            chip.setText(getString(R.string.ratio_chip, getString(ratio.label), ratio.value));
            chip.setChipIconResource(ratio.icon);
            chip.setChipIconVisible(true);
            chip.setChipIconSize(Ui.dp(requireContext(), 18));
            chip.setChecked(ratio == generation.getRatio());
            chip.setOnCheckedChangeListener((button, checked) -> {
                if (checked) {
                    generation.setRatio(ratio);
                    updateSummary();
                }
            });
            binding.ratioChips.addView(chip);
        }
    }

    private void setUpMoreOptions() {
        binding.etNegative.setText(generation.getNegativePrompt());
        binding.etNegative.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                generation.setNegativePrompt(text.toString());
            }
        });
        setMoreOpen(!generation.getNegativePrompt().trim().isEmpty());
        binding.btnMore.setOnClickListener(v -> setMoreOpen(!moreOpen));
    }

    private void setMoreOpen(boolean open) {
        moreOpen = open;
        Ui.show(binding.moreGroup, open);
        binding.btnMore.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_tune, 0,
                open ? R.drawable.ic_collapse : R.drawable.ic_expand, 0);
        if (open) {
            binding.scroll.post(() -> binding.scroll.smoothScrollTo(0, binding.moreGroup.getBottom()));
        }
    }

    // Model and sharing

    private void setUpModelAndSharing() {
        binding.btnModel.getRoot().setOnClickListener(v -> {
            if (getChildFragmentManager().findFragmentByTag(ModelTreeDialog.TAG) == null) {
                Ui.hideKeyboard(requireActivity(), binding.etPrompt);
                ModelTreeDialog.from(v).show(getChildFragmentManager(), ModelTreeDialog.TAG);
            }
        });
        Rows.toggle(binding.rowShare, R.drawable.ic_public, R.string.share_in_explore,
                getString(R.string.share_in_explore_summary), generation.isShared(), shared -> {
                    generation.setShared(shared);
                    updateSummary();
                });
        generation.getChosenModel().observe(getViewLifecycleOwner(), model -> {
            String name = model != null ? model.getName() : getString(R.string.model_default);
            binding.btnModel.name.setText(name);
            binding.btnModel.getRoot().setContentDescription(getString(R.string.model_button, name));
            binding.tilNegative.setHelperText(model != null && !model.supportsNegativePrompt()
                    ? getString(R.string.negative_not_supported, model.getName()) : null);
            updateSummary();
        });
        // The server's list may have changed since it was last loaded
        generation.loadModels();
        Ui.onReconnect(getViewLifecycleOwner(), generation::reloadModelsIfFailed);
    }

    private void updateSummary() {
        binding.styleName.setText(generation.getStyle().getName());
        String look = getString(R.string.style_and_ratio, generation.getStyle().getName(),
                getString(R.string.ratio_chip, getString(generation.getRatio().label), generation.getRatio().value));
        AiModel model = generation.getModel();
        String summary = model != null ? getString(R.string.style_and_ratio, model.getName(), look) : look;
        binding.summary.setText(generation.isShared()
                ? getString(R.string.style_and_ratio, summary, getString(R.string.summary_public)) : summary);
    }

    // Making the image

    private void setUpButtons() {
        binding.btnGenerate.setOnClickListener(v -> generate());
        binding.btnHistory.setOnClickListener(v -> {
            Ui.hideKeyboard(requireActivity(), binding.etPrompt);
            navigator.open(new PromptsFragment());
        });
        binding.btnSurprise.setOnClickListener(v -> {
            List<Idea> ideas = ServiceLocator.content().getContent().getIdeas();
            if (ideas.isEmpty()) {
                ServiceLocator.content().refresh();
                Ui.message(binding.getRoot(), R.string.content_not_loaded, Snackbar.LENGTH_LONG).show();
                return;
            }
            Ui.haptic(v);
            useIdea(ideas.get(new Random().nextInt(ideas.size())));
        });
        binding.btnRetry.setOnClickListener(v -> {
            generation.reset();
            if (generation.getRecording() != null) {
                generation.generateFromRecording();
            } else {
                generate();
            }
        });
        binding.btnDismissError.setOnClickListener(v -> generation.reset());
        binding.btnCancel.setOnClickListener(v -> generation.cancel());
        binding.btnExplore.setOnClickListener(v -> navigator.selectTab(Navigator.Tab.EXPLORE));
    }

    private void generate() {
        if (generation.getDraft().trim().isEmpty()) {
            shake(binding.promptCard);
            Ui.message(binding.getRoot(), R.string.error_prompt_empty, Snackbar.LENGTH_SHORT).show();
            Ui.startTyping(requireActivity(), binding.etPrompt);
            return;
        }
        Ui.haptic(binding.btnGenerate);
        Ui.hideKeyboard(requireActivity(), binding.etPrompt);
        binding.etPrompt.clearFocus();
        generation.generate();
    }

    private void render(UiState<HistoryItem> state) {
        boolean working = state.getStatus() == UiState.Status.LOADING;
        showCreating(working);
        Ui.show(binding.error, state.getStatus() == UiState.Status.ERROR);
        if (state.getStatus() == UiState.Status.ERROR) {
            binding.errorText.setText(state.getErrorMessage());
        } else if (state.getStatus() == UiState.Status.SUCCESS) {
            HistoryItem creation = state.getData();
            generation.reset();
            navigator.open(CreationFragment.newInstance(creation.getId(), true));
        }
    }

    private void showCreating(boolean show) {
        handler.removeCallbacks(ticker);
        if (show) {
            GenerationRequest running = generation.getRunning();
            binding.creatingPrompt.setText(running != null ? running.getPrompt() : generation.getDraft());
            shownStep = -1;
            ticker.run();
            binding.creating.showNow();
        } else {
            binding.creating.hide();
        }
    }

    /** Updates the time and the step while the image is made. */
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (binding == null) {
                return;
            }
            long elapsed = SystemClock.elapsedRealtime() - generation.getStartedAt();
            long seconds = elapsed / 1000;
            binding.elapsed.setText(String.format(Locale.getDefault(), "%d:%02d", seconds / 60, seconds % 60));
            int step = (int) Math.min(STEPS.length - 1, elapsed / STEP_MS);
            if (step != shownStep) {
                shownStep = step;
                if (step == 0) {
                    binding.step.setCurrentText(getString(STEPS[0]));
                } else {
                    binding.step.setText(getString(STEPS[step]));
                }
            }
            handler.postDelayed(this, 500);
        }
    };

    private static void shake(View view) {
        ObjectAnimator.ofFloat(view, View.TRANSLATION_X, 0, 18, -18, 12, -12, 6, -6, 0)
                .setDuration(420)
                .start();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacks(ticker);
        binding = null;
    }
}
