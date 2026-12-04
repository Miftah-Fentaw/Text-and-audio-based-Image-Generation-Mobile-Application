package com.project.imagegeneration.presentation.view.profile;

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
import com.project.imagegeneration.databinding.FragmentEditProfileBinding;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.viewmodel.AuthViewModel;
import com.project.imagegeneration.util.ServiceLocator;
import com.project.imagegeneration.util.Validators;

public class EditProfileFragment extends Fragment {

    private AuthViewModel viewModel;
    private FragmentEditProfileBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentEditProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Ui.setUpHeader(this, binding.header, R.string.edit_profile);
        if (savedInstanceState == null) {
            binding.etName.setText(ServiceLocator.auth().getCurrentUser().getName());
        }

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getState().observe(getViewLifecycleOwner(), state -> {
            binding.btnSave.setEnabled(state.getStatus() != UiState.Status.LOADING);
            if (state.getStatus() == UiState.Status.SUCCESS) {
                Toast.makeText(requireContext(), R.string.profile_saved, Toast.LENGTH_SHORT).show();
                getParentFragmentManager().popBackStack();
            } else if (state.getStatus() == UiState.Status.ERROR) {
                binding.tilCurrent.setError(state.getErrorMessage());
            }
        });

        binding.btnSave.setOnClickListener(v -> submit());
        Ui.onDone(binding.etNew, this::submit);
    }

    private void submit() {
        String name = binding.etName.getText().toString().trim();
        String current = binding.etCurrent.getText().toString();
        String replacement = binding.etNew.getText().toString();
        boolean changesPassword = !current.isEmpty() || !replacement.isEmpty();

        boolean valid = Ui.check(binding.tilName, !name.isEmpty(), R.string.error_name)
                & Ui.check(binding.tilCurrent, !changesPassword || !current.isEmpty(), R.string.error_password_empty)
                & Ui.check(binding.tilNew, !changesPassword || Validators.isLongEnough(replacement), R.string.error_password_length);
        if (valid) {
            viewModel.updateProfile(name, current, replacement);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
