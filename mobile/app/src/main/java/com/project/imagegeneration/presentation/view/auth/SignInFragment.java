package com.project.imagegeneration.presentation.view.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentSignInBinding;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.viewmodel.AuthViewModel;
import com.project.imagegeneration.util.Validators;

public class SignInFragment extends Fragment {

    private FragmentSignInBinding binding;
    private AuthViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSignInBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Ui.insetTopMargin(binding.dots);
        Ui.padBottom(binding.links);
        AuthActivity activity = (AuthActivity) requireActivity();
        Ui.matchStatusBarToBackground(activity);

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getState().observe(getViewLifecycleOwner(), state -> {
            binding.btnSignIn.setEnabled(state.getStatus() != UiState.Status.LOADING);
            if (state.getStatus() == UiState.Status.SUCCESS) {
                activity.openApp();
            } else if (state.getStatus() == UiState.Status.ERROR) {
                binding.tilPassword.setError(state.getErrorMessage());
            }
        });

        binding.btnSignIn.setOnClickListener(v -> submit());
        Ui.onDone(binding.etPassword, this::submit);
        binding.btnForgot.setOnClickListener(v -> activity.showForgotPassword());
        binding.btnGoToSignup.setOnClickListener(v -> activity.show(new SignUpFragment()));
    }

    private void submit() {
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString();

        boolean valid = Ui.check(binding.tilEmail, Validators.isEmail(email), R.string.error_email)
                & Ui.check(binding.tilPassword, !password.isEmpty(), R.string.error_password_empty);
        if (valid) {
            viewModel.signIn(email, password);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
