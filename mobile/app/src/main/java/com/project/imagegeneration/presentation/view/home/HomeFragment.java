package com.project.imagegeneration.presentation.view.home;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.project.imagegeneration.R;
import com.project.imagegeneration.data.audio.AudioRecorder;
import com.project.imagegeneration.domain.model.GenerationResult;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.presentation.viewmodel.ImageGenerationViewModel;

import java.io.File;
import java.io.IOException;

public class HomeFragment extends Fragment {

    private static final int REQUEST_AUDIO_PERMISSION_CODE = 200;

    private EditText etPrompt;
    private Button btnGenerateText;
    private Button btnRecordAudio;
    private Button btnGenerateAudio;
    private ProgressBar progressBar;
    private TextView tvStatus;
    private ImageView ivResult;

    private ImageGenerationViewModel viewModel;
    private AudioRecorder audioRecorder;
    private File recordedAudioFile;
    private boolean isRecording = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        etPrompt = view.findViewById(R.id.et_prompt);
        btnGenerateText = view.findViewById(R.id.btn_generate_text);
        btnRecordAudio = view.findViewById(R.id.btn_record_audio);
        btnGenerateAudio = view.findViewById(R.id.btn_generate_audio);
        progressBar = view.findViewById(R.id.progress_bar);
        tvStatus = view.findViewById(R.id.tv_status);
        ivResult = view.findViewById(R.id.iv_result);

        audioRecorder = new AudioRecorder();
        viewModel = new ViewModelProvider(requireActivity()).get(ImageGenerationViewModel.class);

        viewModel.getGenerationState().observe(getViewLifecycleOwner(), this::handleUiState);

        btnGenerateText.setOnClickListener(v -> {
            String prompt = etPrompt.getText().toString();
            viewModel.generateFromText(prompt);
        });

        btnRecordAudio.setOnClickListener(v -> {
            if (checkAudioPermission()) {
                toggleAudioRecording();
            } else {
                requestAudioPermission();
            }
        });

        btnGenerateAudio.setOnClickListener(v -> {
            if (recordedAudioFile != null && recordedAudioFile.exists()) {
                viewModel.generateFromAudio(recordedAudioFile);
            }
        });

        return view;
    }

    private void toggleAudioRecording() {
        if (!isRecording) {
            try {
                audioRecorder.startRecording(requireContext());
                isRecording = true;
                btnRecordAudio.setText("Stop Recording");
                btnGenerateAudio.setEnabled(false);
                Toast.makeText(requireContext(), "Recording started...", Toast.LENGTH_SHORT).show();
            } catch (IOException e) {
                Toast.makeText(requireContext(), "Failed to start recording", Toast.LENGTH_SHORT).show();
            }
        } else {
            recordedAudioFile = audioRecorder.stopRecording();
            isRecording = false;
            btnRecordAudio.setText("Record Audio");
            if (recordedAudioFile != null && recordedAudioFile.exists()) {
                btnGenerateAudio.setEnabled(true);
                Toast.makeText(requireContext(), "Recording saved!", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void handleUiState(UiState<GenerationResult> state) {
        switch (state.getStatus()) {
            case LOADING:
                progressBar.setVisibility(View.VISIBLE);
                tvStatus.setVisibility(View.GONE);
                btnGenerateText.setEnabled(false);
                btnGenerateAudio.setEnabled(false);
                break;
            case SUCCESS:
                progressBar.setVisibility(View.GONE);
                btnGenerateText.setEnabled(true);
                if (recordedAudioFile != null && recordedAudioFile.exists()) {
                    btnGenerateAudio.setEnabled(true);
                }
                if (state.getData() != null && state.getData().getImageUrl() != null) {
                    Glide.with(this)
                            .load(state.getData().getImageUrl())
                            .into(ivResult);
                }
                break;
            case ERROR:
                progressBar.setVisibility(View.GONE);
                tvStatus.setVisibility(View.VISIBLE);
                tvStatus.setText(state.getErrorMessage());
                btnGenerateText.setEnabled(true);
                if (recordedAudioFile != null && recordedAudioFile.exists()) {
                    btnGenerateAudio.setEnabled(true);
                }
                break;
            case IDLE:
            default:
                progressBar.setVisibility(View.GONE);
                tvStatus.setVisibility(View.GONE);
                break;
        }
    }

    private boolean checkAudioPermission() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestAudioPermission() {
        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_AUDIO_PERMISSION_CODE);
    }
}
