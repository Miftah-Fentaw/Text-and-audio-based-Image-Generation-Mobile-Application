package com.project.imagegeneration.presentation.view.onboarding;

import android.graphics.Paint;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.project.imagegeneration.databinding.ActivityOnboardingBinding;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.view.intro.IntroActivity;
import com.project.imagegeneration.presentation.view.legal.LegalActivity;

/** The welcome screen, shown until the user starts for the first time. */
public class OnboardingActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        ActivityOnboardingBinding binding = ActivityOnboardingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.matchStatusBarToBackground(this);
        Ui.insetTopMargin(binding.dots);
        Ui.padBottom(binding.sheet);

        binding.btnStart.setOnClickListener(v -> IntroActivity.openFirstRun(this));
        binding.btnPrivacy.setPaintFlags(binding.btnPrivacy.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        binding.btnTerms.setPaintFlags(binding.btnTerms.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        binding.btnPrivacy.setOnClickListener(v -> LegalActivity.openPrivacy(this));
        binding.btnTerms.setOnClickListener(v -> LegalActivity.openTerms(this));
    }
}
