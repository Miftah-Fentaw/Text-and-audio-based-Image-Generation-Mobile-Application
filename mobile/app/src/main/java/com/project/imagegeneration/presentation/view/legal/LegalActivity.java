package com.project.imagegeneration.presentation.view.legal;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.ActivityLegalBinding;
import com.project.imagegeneration.presentation.view.Ui;

/** Privacy policy or terms. An activity because it can be opened before signing in. */
public class LegalActivity extends AppCompatActivity {

    private static final String EXTRA_TERMS = "terms";

    public static void openPrivacy(Context context) {
        context.startActivity(new Intent(context, LegalActivity.class));
    }

    public static void openTerms(Context context) {
        context.startActivity(new Intent(context, LegalActivity.class).putExtra(EXTRA_TERMS, true));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(false);
        ActivityLegalBinding binding = ActivityLegalBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        boolean terms = getIntent().getBooleanExtra(EXTRA_TERMS, false);
        Ui.padTop(binding.header.header);
        Ui.padBottom(binding.scroll);
        binding.header.title.setText(terms ? R.string.terms_of_service : R.string.privacy_policy);
        binding.header.btnBack.setOnClickListener(v -> finish());
        binding.body.setText(getText(terms ? R.string.terms_text : R.string.privacy_text));
    }
}
