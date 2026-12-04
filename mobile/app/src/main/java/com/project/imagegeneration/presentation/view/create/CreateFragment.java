package com.project.imagegeneration.presentation.view.create;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;
import com.project.imagegeneration.R;
import com.project.imagegeneration.data.audio.AudioPlayer;
import com.project.imagegeneration.data.audio.AudioRecorder;
import com.project.imagegeneration.databinding.FragmentCreateBinding;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.model.Idea;
import com.project.imagegeneration.domain.model.ImageStyle;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.view.creations.CreationFragment;
import com.project.imagegeneration.presentation.viewmodel.ImageGenerationViewModel;
import com.project.imagegeneration.util.ServiceLocator;

import java.io.File;
import java.io.IOException;

/** Type a prompt or say it, then wait for the image. */
public class CreateFragment extends Fragment {

    private static final String ARG_START_TYPING = "start_typing";

    private final AudioRecorder recorder = new AudioRecorder();
    private final AudioPlayer player = new AudioPlayer();
    private final ActivityResultLauncher<String> microphonePermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    startRecording();
                } else {
                    showMicrophoneDenied();
                }
            });

    private ImageGenerationViewModel viewModel;
    private ObjectAnimator robotAnimation;
    private ObjectAnimator pulseAnimation;
    private long recordingStart;
    private FragmentCreateBinding binding;

    /** @param startTyping opens the keyboard right away */
    public static CreateFragment newInstance(boolean startTyping) {
        Bundle arguments = new Bundle();
        arguments.putBoolean(ARG_START_TYPING, startTyping);
        CreateFragment fragment = new CreateFragment();
        fragment.setArguments(arguments);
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
        Ui.setUpTabHeader(binding.header, R.string.create_image);
        viewModel = new ViewModelProvider(requireActivity()).get(ImageGenerationViewModel.class);

        setUpAnimations();
        setUpMode();
        setUpPrompt();
        setUpIdeas();
        setUpStyles();
        binding.btnGenerate.setOnClickListener(v -> generateFromText());
        binding.btnRecord.setOnClickListener(v -> onBigButton());
        binding.btnRecordAgain.setOnClickListener(v -> requestRecording());
        binding.btnGenerateVoice.setOnClickListener(v -> {
            player.stop();
            viewModel.generateFromRecording(getString(R.string.voice_image));
        });
        binding.btnCancel.setOnClickListener(v -> viewModel.cancel());

        showVoiceState();
        viewModel.getGenerationState().observe(getViewLifecycleOwner(), this::showGenerationState);

        if (savedInstanceState == null && requireArguments().getBoolean(ARG_START_TYPING)
                && viewModel.getGenerationState().getValue().getStatus() != UiState.Status.LOADING) {
            requireArguments().remove(ARG_START_TYPING);
            Ui.startTyping(requireActivity(), binding.etPrompt);
        }
    }

    private void setUpAnimations() {
        robotAnimation = ObjectAnimator.ofFloat(binding.loadingRobot, View.TRANSLATION_Y, 0, -24);
        pulseAnimation = ObjectAnimator.ofPropertyValuesHolder(binding.pulse,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1, 1.35f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1, 1.35f));
        for (ObjectAnimator animation : new ObjectAnimator[]{robotAnimation, pulseAnimation}) {
            animation.setDuration(900);
            animation.setRepeatMode(ValueAnimator.REVERSE);
            animation.setRepeatCount(ValueAnimator.INFINITE);
        }
    }

    private void setUpMode() {
        binding.mode.check(viewModel.isSpeaking() ? R.id.mode_say : R.id.mode_type);
        showMode();
        binding.mode.addOnButtonCheckedListener((group, checkedId, checked) -> {
            if (checked) {
                viewModel.setSpeaking(checkedId == R.id.mode_say);
                showMode();
            }
        });
    }

    private void showMode() {
        boolean speaking = viewModel.isSpeaking();
        Ui.show(binding.panelSay, speaking);
        Ui.show(binding.panelType, !speaking);
        if (!speaking) {
            stopSound();
        }
    }

    private void setUpPrompt() {
        binding.etPrompt.setText(viewModel.getDraft());
        binding.etPrompt.setSelection(binding.etPrompt.length());
        // The view model keeps the text, also when another screen fills it in
        binding.etPrompt.setSaveEnabled(false);
        binding.etPrompt.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                viewModel.setDraft(text.toString());
                binding.tilPrompt.setError(null);
            }
        });
    }

    private void setUpIdeas() {
        for (Idea idea : ServiceLocator.ideas().getIdeas()) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.view_chip, binding.chipsIdeas, false);
            chip.setCheckable(false);
            chip.setText(idea.getTitle());
            chip.setOnClickListener(v -> {
                binding.etPrompt.setText(idea.getPrompt());
                binding.etPrompt.setSelection(binding.etPrompt.length());
            });
            binding.chipsIdeas.addView(chip);
        }
    }

    private void setUpStyles() {
        for (ImageStyle style : ImageStyle.values()) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.view_chip, binding.chipsStyle, false);
            chip.setId(View.generateViewId());
            chip.setText(style.label);
            chip.setChecked(style == viewModel.getStyle());
            chip.setOnCheckedChangeListener((button, checked) -> {
                if (checked) {
                    viewModel.setStyle(style);
                }
            });
            binding.chipsStyle.addView(chip);
            if (chip.isChecked()) {
                Ui.scrollIntoView(binding.styleRow, chip);
            }
        }
    }

    private void generateFromText() {
        if (Ui.check(binding.tilPrompt, !viewModel.getDraft().trim().isEmpty(), R.string.error_prompt_empty)) {
            viewModel.generateFromText();
        }
    }

    private void showGenerationState(UiState<HistoryItem> state) {
        boolean loading = state.getStatus() == UiState.Status.LOADING;
        Ui.show(binding.loading, loading);
        Ui.show(binding.form, !loading);
        if (loading) {
            robotAnimation.start();
        } else {
            robotAnimation.cancel();
        }
        Ui.show(binding.error, state.getStatus() == UiState.Status.ERROR);
        binding.error.setText(state.getErrorMessage());
        if (state.getStatus() == UiState.Status.ERROR) {
            binding.form.scrollTo(0, 0);
        } else if (state.getStatus() == UiState.Status.SUCCESS) {
            viewModel.reset();
            showVoiceState();
            Navigator.from(this).open(CreationFragment.newInstance(state.getData()));
        }
    }

    /** Records, stops, or plays back, depending on what is going on. */
    private void onBigButton() {
        if (recorder.isRecording()) {
            stopRecording();
        } else if (player.isPlaying()) {
            player.stop();
            showVoiceState();
        } else if (viewModel.getRecording() != null) {
            playRecording();
        } else {
            requestRecording();
        }
    }

    private void playRecording() {
        try {
            player.play(viewModel.getRecording(), this::showVoiceState);
        } catch (IOException e) {
            showMessage(R.string.playback_failed);
        }
        showVoiceState();
    }

    private void requestRecording() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            startRecording();
        } else {
            microphonePermission.launch(Manifest.permission.RECORD_AUDIO);
        }
    }

    private void startRecording() {
        player.stop();
        viewModel.deleteRecording();
        try {
            recorder.startRecording(requireContext(), this::stopRecording);
            recordingStart = SystemClock.elapsedRealtime();
        } catch (IOException e) {
            showMessage(R.string.recording_failed);
        }
        showVoiceState();
    }

    private void stopRecording() {
        File file = recorder.stopRecording();
        if (file != null) {
            viewModel.setRecording(file, SystemClock.elapsedRealtime() - recordingStart);
        } else {
            showMessage(R.string.recording_failed);
        }
        showVoiceState();
    }

    private void stopSound() {
        if (recorder.isRecording()) {
            stopRecording();
        }
        if (player.isPlaying()) {
            player.stop();
            showVoiceState();
        }
    }

    private void showVoiceState() {
        boolean recording = recorder.isRecording();
        boolean playing = player.isPlaying();
        boolean ready = !recording && viewModel.getRecording() != null;

        binding.btnRecord.setImageResource(
                recording || playing ? R.drawable.ic_stop : ready ? R.drawable.ic_play : R.drawable.ic_mic);
        binding.btnRecord.setContentDescription(getString(recording ? R.string.stop_recording
                : playing ? R.string.stop_playing : ready ? R.string.play_recording : R.string.start_recording));
        binding.voiceStatus.setText(
                recording ? R.string.voice_recording : ready ? R.string.voice_ready : R.string.voice_idle);
        Ui.show(binding.voiceHint, !recording && !ready);
        Ui.show(binding.btnRecordAgain, ready);
        Ui.show(binding.btnGenerateVoice, ready);

        Ui.show(binding.timer, recording || ready);
        binding.timer.stop();
        binding.timer.setBase(recording ? recordingStart : SystemClock.elapsedRealtime() - viewModel.getRecordingLength());
        if (recording) {
            binding.timer.start();
        }

        // A dark screen would stop the recording
        binding.getRoot().setKeepScreenOn(recording);
        Ui.show(binding.pulse, recording);
        if (recording) {
            pulseAnimation.start();
        } else {
            pulseAnimation.cancel();
        }
    }

    private void showMicrophoneDenied() {
        Ui.message(binding.getRoot(), R.string.microphone_denied, Snackbar.LENGTH_LONG)
                .setAction(R.string.open_settings, v -> startActivity(new Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", requireContext().getPackageName(), null))))
                .show();
    }

    private void showMessage(@StringRes int message) {
        Ui.message(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
    }

    @Override
    public void onStop() {
        super.onStop();
        stopSound();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        robotAnimation.cancel();
        pulseAnimation.cancel();
        binding = null;
    }
}
