package com.project.imagegeneration.presentation.view.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.WindowCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentForgotPasswordBinding;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.viewmodel.AuthViewModel;
import com.project.imagegeneration.util.Validators;

public class ForgotPasswordFragment extends Fragment {

    private FragmentForgotPasswordBinding binding;
    private AuthViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentForgotPasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Ui.setUpHeader(this, binding.header, R.string.reset_password);
        Ui.padBottom(binding.scroll);
        WindowCompat.getInsetsController(requireActivity().getWindow(), view).setAppearanceLightStatusBars(false);

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getState().observe(getViewLifecycleOwner(), state -> {
            binding.btnSave.setEnabled(state.getStatus() != UiState.Status.LOADING);
            if (state.getStatus() == UiState.Status.SUCCESS) {
                Toast.makeText(requireContext(), R.string.password_changed, Toast.LENGTH_LONG).show();
                getParentFragmentManager().popBackStack();
            } else if (state.getStatus() == UiState.Status.ERROR) {
                binding.tilEmail.setError(state.getErrorMessage());
            }
        });

        binding.btnSave.setOnClickListener(v -> submit());
        Ui.onDone(binding.etPassword, this::submit);
    }

    private void submit() {
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString();

        boolean valid = Ui.check(binding.tilEmail, Validators.isEmail(email), R.string.error_email)
                & Ui.check(binding.tilPassword, Validators.isLongEnough(password), R.string.error_password_length);
        if (valid) {
            viewModel.resetPassword(email, password);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
