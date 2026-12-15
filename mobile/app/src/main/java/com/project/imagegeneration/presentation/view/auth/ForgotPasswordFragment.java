package com.project.imagegeneration.presentation.view.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentForgotPasswordBinding;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.viewmodel.AuthViewModel;
import com.project.imagegeneration.util.ServiceLocator;
import com.project.imagegeneration.util.Validators;

/**
 * Accounts on the phone get a new password at once. Accounts on the server get an email with a link,
 * since only the owner of the address may choose a new one.
 */
public class ForgotPasswordFragment extends Fragment {

    private FragmentForgotPasswordBinding binding;
    private AuthViewModel viewModel;
    private boolean onServer;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentForgotPasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding.header.title.setText(null);
        binding.header.btnBack.setOnClickListener(v -> getParentFragmentManager().popBackStack());

        onServer = ServiceLocator.auth().isOnServer();
        binding.intro.setText(onServer ? R.string.reset_message_server : R.string.reset_message_phone);
        binding.btnSave.setText(onServer ? R.string.send_link : R.string.save_password);
        Ui.show(binding.passwordGroup, !onServer);
        binding.etEmail.setImeOptions(onServer
                ? android.view.inputmethod.EditorInfo.IME_ACTION_DONE
                : android.view.inputmethod.EditorInfo.IME_ACTION_NEXT);

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getState().observe(getViewLifecycleOwner(), state -> {
            Ui.busy(binding.btnSave, binding.progress, state.getStatus() == UiState.Status.LOADING);
            if (state.getStatus() == UiState.Status.SUCCESS) {
                if (onServer) {
                    String email = String.valueOf(binding.etEmail.getText()).trim();
                    Ui.showMessage(binding.message, getString(R.string.reset_link_sent, email), false);
                } else {
                    Toast.makeText(requireContext(), R.string.password_changed, Toast.LENGTH_LONG).show();
                    getParentFragmentManager().popBackStack();
                }
            } else if (state.getStatus() == UiState.Status.ERROR) {
                Ui.showMessage(binding.message, state.getErrorMessage(), true);
            }
        });

        binding.btnSave.setOnClickListener(v -> submit());
        Ui.onDone(onServer ? binding.etEmail : binding.etPassword, this::submit);
    }

    private void submit() {
        String email = String.valueOf(binding.etEmail.getText()).trim();
        String password = String.valueOf(binding.etPassword.getText());

        boolean valid = Ui.check(binding.tilEmail, Validators.isEmail(email), R.string.error_email)
                & (onServer || Ui.check(binding.tilPassword, Validators.isLongEnough(password),
                R.string.error_password_length));
        if (valid) {
            Ui.showMessage(binding.message, null, true);
            Ui.hideKeyboard(requireActivity(), binding.etEmail);
            viewModel.resetPassword(email, onServer ? null : password);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
