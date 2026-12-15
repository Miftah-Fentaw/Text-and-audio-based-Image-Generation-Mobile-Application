package com.project.imagegeneration.presentation.view.create;

import android.Manifest;
import android.app.Dialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.project.imagegeneration.R;
import com.project.imagegeneration.data.audio.AudioPlayer;
import com.project.imagegeneration.data.audio.AudioRecorder;
import com.project.imagegeneration.data.local.AppPreferences;
import com.project.imagegeneration.data.speech.SpeechToText;
import com.project.imagegeneration.databinding.SheetVoiceBinding;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.viewmodel.ImageGenerationViewModel;
import com.project.imagegeneration.util.ServiceLocator;

import java.io.File;
import java.io.IOException;
import java.util.Locale;

/**
 * Listens to a spoken prompt. Normally the phone turns speech into text while the user talks, and
 * the words go to the prompt field to be checked. When the phone cannot do that, the sheet records
 * instead, and the recording is sent to the server.
 */
public class VoiceSheet extends BottomSheetDialogFragment {

    /** Fragment result with the words that were heard. */
    public static final String RESULT = "voice_result";
    public static final String RESULT_TEXT = "text";
    /** Fragment result when a recording was sent to the server. */
    public static final String RESULT_RECORDING_SENT = "recording_sent";

    private static final String STATE_TEXT = "text";
    private static final String STATE_RECORDING_MODE = "recording_mode";
    private static final long TICK_MS = 80;

    private enum Phase { IDLE, LISTENING, HEARD, RECORDING, RECORDED, PLAYING }

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final AudioRecorder recorder = new AudioRecorder();
    private final AudioPlayer player = new AudioPlayer();
    private final ActivityResultLauncher<String> microphonePermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    startListening();
                } else {
                    showMicrophoneDenied();
                }
            });

    private SheetVoiceBinding binding;
    private ImageGenerationViewModel generation;
    private SpeechToText speech;
    private Phase phase = Phase.IDLE;
    /** Words heard in earlier turns, when the user adds more. */
    private String heard = "";
    private String partial = "";
    private boolean recordingMode;
    private long recordingStart;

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
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = SheetVoiceBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        generation = new ViewModelProvider(requireActivity()).get(ImageGenerationViewModel.class);
        speech = new SpeechToText(requireContext());
        Ui.padBottom(binding.sheet);

        boolean phoneCanListen = SpeechToText.isAvailable(requireContext())
                && AppPreferences.VOICE_ON_PHONE.equals(ServiceLocator.preferences().getVoiceMode());
        recordingMode = savedInstanceState != null
                ? savedInstanceState.getBoolean(STATE_RECORDING_MODE) : !phoneCanListen;
        if (savedInstanceState != null) {
            heard = savedInstanceState.getString(STATE_TEXT, "");
        }

        binding.btnMic.setOnClickListener(v -> onMic());
        binding.btnPrimary.setOnClickListener(v -> onPrimary());
        binding.btnSecondary.setOnClickListener(v -> onSecondary());

        if (recordingMode && generation.getRecording() != null) {
            show(Phase.RECORDED);
        } else if (!heard.isEmpty()) {
            show(Phase.HEARD);
        } else {
            show(Phase.IDLE);
            if (savedInstanceState == null) {
                requestListening();
            }
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_TEXT, heard);
        outState.putBoolean(STATE_RECORDING_MODE, recordingMode);
    }

    private void onMic() {
        switch (phase) {
            case LISTENING:
                speech.stop();
                break;
            case RECORDING:
                stopRecording();
                break;
            case RECORDED:
                play();
                break;
            case PLAYING:
                player.stop();
                show(Phase.RECORDED);
                break;
            default:
                requestListening();
        }
    }

    private void onPrimary() {
        if (phase == Phase.HEARD) {
            Bundle result = new Bundle();
            result.putString(RESULT_TEXT, heard);
            getParentFragmentManager().setFragmentResult(RESULT, result);
            dismiss();
        } else if (phase == Phase.RECORDED || phase == Phase.PLAYING) {
            player.stop();
            generation.generateFromRecording();
            Bundle result = new Bundle();
            result.putBoolean(RESULT_RECORDING_SENT, true);
            getParentFragmentManager().setFragmentResult(RESULT, result);
            dismiss();
        }
    }

    private void onSecondary() {
        if (phase == Phase.HEARD) {
            // Add more words to the ones already heard
            requestListening();
        } else if (phase == Phase.RECORDED || phase == Phase.PLAYING) {
            player.stop();
            generation.deleteRecording();
            requestListening();
        } else {
            dismiss();
        }
    }

    private void requestListening() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            startListening();
        } else {
            microphonePermission.launch(Manifest.permission.RECORD_AUDIO);
        }
    }

    private void startListening() {
        if (binding == null) {
            return;
        }
        Ui.haptic(binding.getRoot());
        if (recordingMode) {
            startRecording();
            return;
        }
        partial = "";
        show(Phase.LISTENING);
        binding.status.setText(R.string.voice_starting);
        speech.start(ServiceLocator.preferences().getVoiceLanguage(), new SpeechToText.Listener() {
            @Override
            public void onListening() {
                if (binding != null) {
                    binding.status.setText(R.string.voice_listening);
                }
            }

            @Override
            public void onLevel(float level) {
                if (binding != null) {
                    binding.orb.setLevel(level);
                }
            }

            @Override
            public void onPartial(String text) {
                partial = text;
                showTranscript();
            }

            @Override
            public void onResult(String text) {
                heard = join(heard, text);
                partial = "";
                if (binding != null) {
                    Ui.haptic(binding.getRoot());
                    show(Phase.HEARD);
                }
            }

            @Override
            public void onError(SpeechToText.Problem problem) {
                partial = "";
                if (binding == null) {
                    return;
                }
                switch (problem) {
                    case NO_PERMISSION:
                        show(Phase.IDLE);
                        showMicrophoneDenied();
                        break;
                    case UNAVAILABLE:
                        // Fall back to a recording that the server turns into words
                        recordingMode = true;
                        show(heard.isEmpty() ? Phase.IDLE : Phase.HEARD);
                        if (heard.isEmpty()) {
                            binding.status.setText(R.string.voice_unavailable);
                        }
                        break;
                    case BUSY:
                        show(heard.isEmpty() ? Phase.IDLE : Phase.HEARD);
                        binding.status.setText(R.string.voice_busy);
                        break;
                    default:
                        show(heard.isEmpty() ? Phase.IDLE : Phase.HEARD);
                        if (heard.isEmpty()) {
                            binding.status.setText(R.string.voice_nothing);
                        }
                }
            }
        });
    }

    private void startRecording() {
        player.stop();
        generation.deleteRecording();
        try {
            recorder.startRecording(requireContext(), this::stopRecording);
            recordingStart = SystemClock.elapsedRealtime();
            show(Phase.RECORDING);
            handler.post(recordingTick);
        } catch (IOException e) {
            show(Phase.IDLE);
            binding.status.setText(R.string.recording_failed);
        }
    }

    private void stopRecording() {
        handler.removeCallbacks(recordingTick);
        File file = recorder.stopRecording();
        if (binding == null) {
            if (file != null) {
                file.delete();
            }
            return;
        }
        if (file != null) {
            generation.setRecording(file, SystemClock.elapsedRealtime() - recordingStart);
            Ui.haptic(binding.getRoot());
            show(Phase.RECORDED);
        } else {
            show(Phase.IDLE);
            binding.status.setText(R.string.recording_failed);
        }
    }

    private final Runnable recordingTick = new Runnable() {
        @Override
        public void run() {
            if (binding == null || !recorder.isRecording()) {
                return;
            }
            binding.orb.setLevel(recorder.getLevel());
            showTimer(SystemClock.elapsedRealtime() - recordingStart);
            handler.postDelayed(this, TICK_MS);
        }
    };

    private void play() {
        File recording = generation.getRecording();
        if (recording == null) {
            show(Phase.IDLE);
            return;
        }
        try {
            player.play(recording, () -> {
                if (binding != null) {
                    show(Phase.RECORDED);
                }
            });
            show(Phase.PLAYING);
        } catch (IOException e) {
            binding.status.setText(R.string.playback_failed);
        }
    }

    /** Puts every part of the sheet in the state of the given phase. */
    private void show(Phase newPhase) {
        phase = newPhase;
        boolean listening = phase == Phase.LISTENING || phase == Phase.RECORDING;
        binding.orb.setListening(listening);
        binding.getRoot().setKeepScreenOn(listening);
        setCancelable(!listening);

        binding.title.setText(recordingMode ? R.string.voice_record_title : R.string.voice_title);
        binding.btnMic.setImageResource(listening || phase == Phase.PLAYING ? R.drawable.ic_stop
                : phase == Phase.RECORDED ? R.drawable.ic_play : R.drawable.ic_mic);
        binding.btnMic.setContentDescription(getString(
                phase == Phase.LISTENING ? R.string.voice_stop
                        : phase == Phase.RECORDING ? R.string.stop_recording
                        : phase == Phase.RECORDED ? R.string.play_recording
                        : phase == Phase.PLAYING ? R.string.stop_playing
                        : recordingMode ? R.string.start_recording : R.string.voice_start));

        binding.status.setText(statusOf(phase));
        showTranscript();
        Ui.show(binding.hint, phase == Phase.IDLE);
        binding.hint.setText(recordingMode ? R.string.voice_record_note : R.string.voice_example);

        boolean recordingShown = phase == Phase.RECORDING || phase == Phase.RECORDED || phase == Phase.PLAYING;
        Ui.show(binding.timer, recordingShown);
        if (phase == Phase.RECORDED || phase == Phase.PLAYING) {
            showTimer(generation.getRecordingLength());
        }

        Ui.show(binding.actions, !listening);
        boolean hasResult = phase == Phase.HEARD || phase == Phase.RECORDED || phase == Phase.PLAYING;
        Ui.show(binding.btnPrimary, hasResult);
        binding.btnPrimary.setText(phase == Phase.HEARD ? R.string.voice_use : R.string.create_from_recording);
        binding.btnPrimary.setIconResource(phase == Phase.HEARD ? R.drawable.ic_check : R.drawable.ic_sparkle);
        binding.btnSecondary.setText(phase == Phase.HEARD ? R.string.voice_add_more
                : hasResult ? R.string.record_again : R.string.voice_type_instead);
        binding.btnSecondary.setIconResource(phase == Phase.HEARD || hasResult ? R.drawable.ic_mic : R.drawable.ic_keyboard);
    }

    @StringRes
    private int statusOf(Phase phase) {
        switch (phase) {
            case LISTENING:
                return R.string.voice_listening;
            case HEARD:
                return R.string.voice_heard;
            case RECORDING:
                return R.string.voice_recording;
            case RECORDED:
            case PLAYING:
                return R.string.voice_recorded;
            default:
                return R.string.voice_tap_to_start;
        }
    }

    /** The words heard so far, with the unfinished part in a lighter colour. */
    private void showTranscript() {
        if (binding == null) {
            return;
        }
        SpannableStringBuilder text = new SpannableStringBuilder(heard);
        if (!partial.isEmpty()) {
            int start = text.length() + (heard.isEmpty() ? 0 : 1);
            text.append(heard.isEmpty() ? "" : " ").append(partial);
            text.setSpan(new ForegroundColorSpan(ContextCompat.getColor(requireContext(), R.color.text_secondary)),
                    start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        binding.transcript.setText(text);
        Ui.show(binding.transcript, text.length() > 0 || phase == Phase.LISTENING);
    }

    private void showTimer(long elapsed) {
        long seconds = Math.min(elapsed, AudioRecorder.MAX_DURATION_MS) / 1000;
        binding.timer.setText(String.format(Locale.ROOT, "%d:%02d / 1:00", seconds / 60, seconds % 60));
    }

    private void showMicrophoneDenied() {
        if (binding == null) {
            return;
        }
        binding.status.setText(R.string.microphone_denied);
        binding.btnSecondary.setText(R.string.open_settings);
        binding.btnSecondary.setIconResource(R.drawable.ic_settings);
        binding.btnSecondary.setOnClickListener(v -> {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", requireContext().getPackageName(), null)));
            binding.btnSecondary.setOnClickListener(again -> onSecondary());
        });
    }

    private static String join(String first, String second) {
        if (first.isEmpty()) {
            return capitalize(second);
        }
        return first + " " + second;
    }

    private static String capitalize(String text) {
        return text.isEmpty() ? text : text.substring(0, 1).toUpperCase(Locale.getDefault()) + text.substring(1);
    }

    @Override
    public void onStop() {
        super.onStop();
        // Leaving the app stops the microphone; what was heard or recorded stays
        if (phase == Phase.LISTENING) {
            speech.cancel();
            show(heard.isEmpty() ? Phase.IDLE : Phase.HEARD);
        } else if (phase == Phase.RECORDING) {
            stopRecording();
        } else if (phase == Phase.PLAYING) {
            player.stop();
            show(Phase.RECORDED);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacksAndMessages(null);
        speech.destroy();
        if (recorder.isRecording()) {
            File file = recorder.stopRecording();
            if (file != null) {
                file.delete();
            }
        }
        player.stop();
        binding = null;
    }
}
