package com.project.imagegeneration.presentation.view.auth;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.lifecycle.ViewModelProvider;

import com.project.imagegeneration.BuildConfig;
import com.project.imagegeneration.R;
import com.project.imagegeneration.data.auth.GoogleSignIn;
import com.project.imagegeneration.databinding.ActivityAuthBinding;
import com.project.imagegeneration.domain.model.GoogleAccount;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.presentation.view.MainActivity;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.view.legal.LegalActivity;
import com.project.imagegeneration.presentation.viewmodel.AuthViewModel;

/** Sign in with Google, the only way into the app. Debug builds also offer a test user. */
public class AuthActivity extends AppCompatActivity {

    private static final String EXTRA_SESSION_ENDED = "session_ended";

    private ActivityAuthBinding binding;
    private AuthViewModel viewModel;
    private CancellationSignal cancel;

    /** @param sessionEnded whether to tell the user that the server signed them out */
    public static void open(Context context, boolean sessionEnded) {
        context.startActivity(new Intent(context, AuthActivity.class)
                .putExtra(EXTRA_SESSION_ENDED, sessionEnded)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.goEdgeToEdge(this);
        binding = ActivityAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Ui.padBottom(binding.content);

        binding.wall.setPictures(R.drawable.idea_skycity, R.drawable.idea_fox, R.drawable.idea_whale,
                R.drawable.idea_neon, R.drawable.idea_treehouse, R.drawable.idea_balloons,
                R.drawable.idea_planet, R.drawable.idea_lighthouse, R.drawable.idea_garden,
                R.drawable.idea_moon, R.drawable.idea_ramen, R.drawable.idea_coffee);
        setUpTerms();

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getState().observe(this, state -> {
            boolean busy = state.getStatus() == UiState.Status.LOADING;
            binding.btnGoogle.setEnabled(!busy);
            binding.btnGoogle.setTextScaleX(busy ? 0f : 1f);
            binding.btnGoogle.setIcon(busy ? null : AppCompatResources.getDrawable(this, R.drawable.ic_google));
            Ui.show(binding.progress, busy);
            binding.btnTestUser.setEnabled(!busy);
            if (state.getStatus() == UiState.Status.SUCCESS) {
                openApp();
            } else if (state.getStatus() == UiState.Status.ERROR) {
                Ui.showMessage(binding.message, state.getErrorMessage(), true);
                viewModel.reset();
            }
        });

        binding.btnGoogle.setOnClickListener(v -> signInWithGoogle());
        // Only debug builds can be tried without a Google Cloud project
        Ui.show(binding.btnTestUser, BuildConfig.DEBUG);
        binding.btnTestUser.setOnClickListener(v -> viewModel.signInWithGoogle(GoogleAccount.testUser()));

        if (savedInstanceState == null && getIntent().getBooleanExtra(EXTRA_SESSION_ENDED, false)) {
            Ui.showMessage(binding.message, getString(R.string.session_ended), true);
        }
    }

    private void signInWithGoogle() {
        Ui.showMessage(binding.message, null, true);
        viewModel.startSigningIn();
        cancel = new CancellationSignal();
        GoogleSignIn.signIn(this, cancel, new GoogleSignIn.Result() {
            @Override
            public void onAccount(GoogleAccount account) {
                viewModel.signInWithGoogle(account);
            }

            @Override
            public void onCancelled() {
                viewModel.reset();
            }

            @Override
            public void onError(String message) {
                viewModel.showError(message);
            }
        });
    }

    /** "By continuing, you agree to the Privacy Policy and Terms of Service", with links. */
    private void setUpTerms() {
        SpannableStringBuilder text = new SpannableStringBuilder(getString(R.string.auth_terms)).append(' ');
        addLink(text, R.string.privacy_policy, () -> LegalActivity.openPrivacy(this));
        text.append(' ').append(getString(R.string.and)).append(' ');
        addLink(text, R.string.terms_of_service, () -> LegalActivity.openTerms(this));
        text.append('.');
        binding.terms.setText(text);
        binding.terms.setMovementMethod(LinkMovementMethod.getInstance());
    }

    private void addLink(SpannableStringBuilder text, @StringRes int label, Runnable onClick) {
        int start = text.length();
        text.append(getString(label));
        text.setSpan(new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                onClick.run();
            }

            @Override
            public void updateDrawState(@NonNull TextPaint paint) {
                paint.setColor(paint.linkColor);
                paint.setUnderlineText(true);
            }
        }, start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private void openApp() {
        startActivity(new Intent(this, MainActivity.class));
        overridePendingTransition(R.anim.activity_enter, R.anim.activity_exit);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cancel != null && isFinishing()) {
            cancel.cancel();
        }
    }
}
