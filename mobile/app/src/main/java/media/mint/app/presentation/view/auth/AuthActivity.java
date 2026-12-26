package media.mint.app.presentation.view.auth;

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
import androidx.lifecycle.ViewModelProvider;

import media.mint.app.R;
import media.mint.app.data.api.Connectivity;
import media.mint.app.data.auth.GoogleSignIn;
import media.mint.app.databinding.ActivityAuthBinding;
import media.mint.app.domain.model.GoogleAccount;
import media.mint.app.presentation.state.UiState;
import media.mint.app.presentation.view.MainActivity;
import media.mint.app.presentation.view.Ui;
import media.mint.app.presentation.widget.LoadingOverlay;
import media.mint.app.presentation.view.legal.LegalActivity;
import media.mint.app.presentation.viewmodel.AuthViewModel;
import media.mint.app.util.ServiceLocator;

/** Sign in with Google, the only way into the app. */
public class AuthActivity extends AppCompatActivity {

    private static final String EXTRA_SESSION_ENDED = "session_ended";
    /** Degrees the picture columns lean to the right */
    private static final float WALL_TILT = 8f;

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

        // Photos from Unsplash (see docs/design.md) and the logo. Every third picture goes to the
        // same column, so each column shows the logo twice in a round, with two or three photos
        // between: left P L P P L P P, middle P P L P P L P, right L P P L P P.
        int logo = R.drawable.wall_logo;
        binding.wall.setPictures(R.drawable.wall_neon, R.drawable.wall_leopard, logo,
                logo, R.drawable.wall_bridge, R.drawable.wall_santorini,
                R.drawable.wall_peak, logo, R.drawable.wall_cafe,
                R.drawable.wall_coffee, R.drawable.wall_blossom, logo,
                logo, R.drawable.wall_rock, R.drawable.wall_balloon,
                R.drawable.wall_boat, logo, R.drawable.wall_vegetables,
                R.drawable.wall_cow, R.drawable.wall_lily);
        binding.wall.setTilt(WALL_TILT);
        setUpTerms();

        LoadingOverlay loading = LoadingOverlay.attach(this);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getState().observe(this, state -> {
            boolean busy = state.getStatus() == UiState.Status.LOADING;
            // The screen stays as it is under the overlay; the button only stops taking taps
            binding.btnGoogle.setClickable(!busy);
            loading.setShowing(busy, R.string.signing_in);
            if (state.getStatus() == UiState.Status.SUCCESS) {
                openApp();
            } else if (state.getStatus() == UiState.Status.ERROR) {
                Ui.showMessage(binding.message, state.getErrorMessage(), true);
                viewModel.reset();
            }
        });

        binding.btnGoogle.setOnClickListener(v -> signInWithGoogle(loading));

        if (savedInstanceState == null && getIntent().getBooleanExtra(EXTRA_SESSION_ENDED, false)) {
            Ui.showMessage(binding.message, getString(R.string.session_ended), true);
        }
    }

    private void signInWithGoogle(LoadingOverlay loading) {
        if (!ServiceLocator.auth().isSetUp()) {
            Ui.showMessage(binding.message, getString(R.string.supabase_not_set_up), true);
            return;
        }
        if (Connectivity.hasNoNetwork()) {
            Ui.showMessage(binding.message, getString(R.string.error_offline), true);
            return;
        }
        Ui.showMessage(binding.message, null, true);
        // Choosing an account may take as long as it takes
        loading.setTellsWhenSlow(false);
        viewModel.startSigningIn();
        cancel = new CancellationSignal();
        GoogleSignIn.signIn(this, cancel, new GoogleSignIn.Result() {
            @Override
            public void onAccount(GoogleAccount account) {
                loading.setTellsWhenSlow(true);
                viewModel.signInWithGoogle(account);
            }

            @Override
            public void onCancelled() {
                viewModel.reset();
            }

            @Override
            public void onError(String message) {
                viewModel.showError(Connectivity.hasNoNetwork() ? getString(R.string.error_offline) : message);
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
