package com.project.imagegeneration.presentation.view.profile;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.DialogPasswordBinding;
import com.project.imagegeneration.databinding.FragmentEditProfileBinding;
import com.project.imagegeneration.domain.model.User;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.viewmodel.AuthViewModel;
import com.project.imagegeneration.util.ServiceLocator;
import com.project.imagegeneration.util.Validators;

/** Name and password, and deleting the account. */
public class EditProfileFragment extends Fragment {

    private static final String STATE_DELETING = "deleting";

    private AuthViewModel viewModel;
    private FragmentEditProfileBinding binding;
    /** Whether the running request deletes the account, rather than saving it. */
    private boolean deleting;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentEditProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Ui.setUpHeader(this, binding.header, R.string.edit_profile);
        User user = ServiceLocator.auth().getCurrentUser();
        if (user == null) {
            return;
        }
        deleting = savedInstanceState != null && savedInstanceState.getBoolean(STATE_DELETING);
        if (savedInstanceState == null) {
            binding.etName.setText(user.getName());
        }
        binding.etEmail.setText(user.getEmail());
        showInitials();
        binding.etName.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                showInitials();
            }
        });

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getState().observe(getViewLifecycleOwner(), state -> {
            boolean busy = state.getStatus() == UiState.Status.LOADING;
            Ui.busy(binding.btnSave, binding.progress, busy && !deleting);
            binding.btnDelete.setEnabled(!busy);
            if (state.getStatus() == UiState.Status.SUCCESS) {
                if (deleting) {
                    ServiceLocator.library().forget(user.getId());
                    Toast.makeText(requireContext(), R.string.account_deleted, Toast.LENGTH_LONG).show();
                    Navigator.from(this).leave(false);
                } else {
                    Toast.makeText(requireContext(), R.string.profile_saved, Toast.LENGTH_SHORT).show();
                    getParentFragmentManager().popBackStack();
                }
            } else if (state.getStatus() == UiState.Status.ERROR) {
                Ui.showMessage(binding.message, state.getErrorMessage(), true);
                binding.scroll.smoothScrollTo(0, 0);
                viewModel.reset();
            }
        });

        binding.btnSave.setOnClickListener(v -> submit());
        Ui.onDone(binding.etNew, this::submit);
        binding.btnDelete.setOnClickListener(v -> confirmDelete());
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_DELETING, deleting);
    }

    private void showInitials() {
        String name = String.valueOf(binding.etName.getText()).trim();
        binding.avatar.setText(name.isEmpty() ? "" : new User("", name, "").getInitials());
    }

    private void submit() {
        String name = String.valueOf(binding.etName.getText()).trim();
        String current = String.valueOf(binding.etCurrent.getText());
        String replacement = String.valueOf(binding.etNew.getText());
        boolean changesPassword = !current.isEmpty() || !replacement.isEmpty();

        // Not short-circuited, so that every problem is shown at once
        boolean valid = Ui.check(binding.tilName, !name.isEmpty(), R.string.error_name)
                & Ui.check(binding.tilCurrent, !changesPassword || !current.isEmpty(), R.string.error_password_empty)
                & Ui.check(binding.tilNew, !changesPassword || Validators.isLongEnough(replacement), R.string.error_password_length);
        if (valid) {
            deleting = false;
            Ui.showMessage(binding.message, null, true);
            Ui.hideKeyboard(requireActivity(), binding.etName);
            viewModel.updateProfile(name, current, replacement);
        }
    }

    /** Asks for the password, since deleting cannot be undone. */
    private void confirmDelete() {
        DialogPasswordBinding field = DialogPasswordBinding.inflate(getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_account)
                .setMessage(R.string.delete_account_confirm)
                .setView(field.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete_forever, null)
                .create();
        Runnable delete = () -> {
            String password = String.valueOf(field.etPassword.getText());
            if (Ui.check(field.tilPassword, !password.isEmpty(), R.string.error_password_empty)) {
                dialog.dismiss();
                deleting = true;
                viewModel.deleteAccount(password);
            }
        };
        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.error));
            // Stays open when the password is missing
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> delete.run());
            field.etPassword.requestFocus();
        });
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
        Ui.onDone(field.etPassword, delete);
        dialog.show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
