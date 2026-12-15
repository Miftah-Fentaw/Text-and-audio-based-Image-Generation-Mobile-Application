package com.project.imagegeneration.presentation.view.auth;

import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentSignUpBinding;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.view.legal.LegalActivity;
import com.project.imagegeneration.presentation.viewmodel.AuthViewModel;
import com.project.imagegeneration.util.Validators;

public class SignUpFragment extends Fragment {

    private FragmentSignUpBinding binding;
    private AuthViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSignUpBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        AuthActivity activity = (AuthActivity) requireActivity();

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getState().observe(getViewLifecycleOwner(), state -> {
            Ui.busy(binding.btnSignUp, binding.progress, state.getStatus() == UiState.Status.LOADING);
            if (state.getStatus() == UiState.Status.SUCCESS) {
                activity.openApp();
            } else if (state.getStatus() == UiState.Status.ERROR) {
                Ui.showMessage(binding.message, state.getErrorMessage(), true);
            }
        });

        binding.btnSignUp.setOnClickListener(v -> submit());
        Ui.onDone(binding.etPassword, this::submit);
        binding.btnGoToSignin.setOnClickListener(v -> activity.show(SignInFragment.newInstance(false)));
        setUpTerms();
    }

    /** "By creating an account you agree to our Privacy Policy and Terms of Service", with links. */
    private void setUpTerms() {
        SpannableStringBuilder text = new SpannableStringBuilder(getString(R.string.terms_note)).append(' ');
        addLink(text, R.string.privacy_policy, () -> LegalActivity.openPrivacy(requireContext()));
        text.append(' ').append(getString(R.string.and)).append(' ');
        addLink(text, R.string.terms_of_service, () -> LegalActivity.openTerms(requireContext()));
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
                paint.setUnderlineText(false);
            }
        }, start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private void submit() {
        String name = String.valueOf(binding.etName.getText()).trim();
        String email = String.valueOf(binding.etEmail.getText()).trim();
        String password = String.valueOf(binding.etPassword.getText());

        // Not short-circuited, so that every problem is shown at once
        boolean valid = Ui.check(binding.tilName, !name.isEmpty(), R.string.error_name)
                & Ui.check(binding.tilEmail, Validators.isEmail(email), R.string.error_email)
                & Ui.check(binding.tilPassword, Validators.isLongEnough(password), R.string.error_password_length);
        if (valid) {
            Ui.showMessage(binding.message, null, true);
            Ui.hideKeyboard(requireActivity(), binding.etPassword);
            viewModel.signUp(name, email, password);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
