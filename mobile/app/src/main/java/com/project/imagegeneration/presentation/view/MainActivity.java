package com.project.imagegeneration.presentation.view;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.project.imagegeneration.R;
import com.project.imagegeneration.data.audio.AudioRecorder;
import com.project.imagegeneration.domain.model.GenerationResult;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.presentation.viewmodel.ImageGenerationViewModel;

import java.io.File;
import java.io.IOException;

public class MainActivity extends AppCompatActivity {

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        initViews();
        setupViewModel();
        setupListeners();
    }

    private void initViews() {
        etPrompt = findViewById(R.id.et_prompt);
        btnGenerateText = findViewById(R.id.btn_generate_text);
        btnRecordAudio = findViewById(R.id.btn_record_audio);
        btnGenerateAudio = findViewById(R.id.btn_generate_audio);
        progressBar = findViewById(R.id.progress_bar);
        tvStatus = findViewById(R.id.tv_status);
        ivResult = findViewById(R.id.iv_result);

        audioRecorder = new AudioRecorder();
    }

    private void setupViewModel() {
        viewModel = new ViewModelProvider(this).get(ImageGenerationViewModel.class);
        viewModel.getGenerationState().observe(this, this::handleUiState);
    }

    private void setupListeners() {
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
    }

    private void toggleAudioRecording() {
        if (!isRecording) {
            try {
                audioRecorder.startRecording(this);
                isRecording = true;
                btnRecordAudio.setText("Stop Recording");
                btnGenerateAudio.setEnabled(false);
                Toast.makeText(this, "Recording started...", Toast.LENGTH_SHORT).show();
            } catch (IOException e) {
                Toast.makeText(this, "Failed to start recording", Toast.LENGTH_SHORT).show();
            }
        } else {
            recordedAudioFile = audioRecorder.stopRecording();
            isRecording = false;
            btnRecordAudio.setText("Record Audio");
            if (recordedAudioFile != null && recordedAudioFile.exists()) {
                btnGenerateAudio.setEnabled(true);
                Toast.makeText(this, "Recording saved!", Toast.LENGTH_SHORT).show();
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
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestAudioPermission() {
        ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_AUDIO_PERMISSION_CODE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_AUDIO_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                toggleAudioRecording();
            } else {
                Toast.makeText(this, "Audio recording permission is required", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
