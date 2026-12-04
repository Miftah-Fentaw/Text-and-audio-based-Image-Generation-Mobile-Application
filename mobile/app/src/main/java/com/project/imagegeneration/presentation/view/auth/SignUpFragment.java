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
import com.project.imagegeneration.databinding.FragmentSignUpBinding;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.presentation.view.Ui;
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
        Ui.insetTopMargin(binding.dots);
        Ui.padBottom(binding.sheet);
        AuthActivity activity = (AuthActivity) requireActivity();
        Ui.matchStatusBarToBackground(activity);

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getState().observe(getViewLifecycleOwner(), state -> {
            binding.btnSignUp.setEnabled(state.getStatus() != UiState.Status.LOADING);
            if (state.getStatus() == UiState.Status.SUCCESS) {
                activity.openApp();
            } else if (state.getStatus() == UiState.Status.ERROR) {
                binding.tilEmail.setError(state.getErrorMessage());
            }
        });

        binding.btnSignUp.setOnClickListener(v -> submit());
        Ui.onDone(binding.etPassword, this::submit);
        binding.btnGoToSignin.setOnClickListener(v -> activity.show(new SignInFragment()));
    }

    private void submit() {
        String name = binding.etName.getText().toString().trim();
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString();

        // Not short-circuited, so that every problem is shown at once
        boolean valid = Ui.check(binding.tilName, !name.isEmpty(), R.string.error_name)
                & Ui.check(binding.tilEmail, Validators.isEmail(email), R.string.error_email)
                & Ui.check(binding.tilPassword, Validators.isLongEnough(password), R.string.error_password_length);
        if (valid) {
            viewModel.signUp(name, email, password);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
