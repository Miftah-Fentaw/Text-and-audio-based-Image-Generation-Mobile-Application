package media.mint.app.presentation.view.profile;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import media.mint.app.R;
import media.mint.app.databinding.FragmentEditProfileBinding;
import media.mint.app.domain.model.User;
import media.mint.app.presentation.state.UiState;
import media.mint.app.presentation.view.Navigator;
import media.mint.app.presentation.view.Ui;
import media.mint.app.presentation.widget.LoadingOverlay;
import media.mint.app.presentation.viewmodel.AuthViewModel;
import media.mint.app.util.ServiceLocator;

/** Changes the name shown in the app, or deletes the account. The email comes from Google. */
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
        binding.avatar.setUser(user);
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

        LoadingOverlay loading = LoadingOverlay.attach(this);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getState().observe(getViewLifecycleOwner(), state -> {
            boolean busy = state.getStatus() == UiState.Status.LOADING;
            loading.setShowing(busy, deleting ? R.string.loading_deleting_account : R.string.loading_saving_profile);
            binding.btnSave.setEnabled(!busy);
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
        Ui.onDone(binding.etName, this::submit);
        binding.btnDelete.setOnClickListener(v -> confirmDelete());
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_DELETING, deleting);
    }

    /** The letters follow the name while it is typed, when there is no Google picture. */
    private void showInitials() {
        String name = String.valueOf(binding.etName.getText()).trim();
        binding.avatar.setInitials(name.isEmpty() ? "" : new User("", name, "").getInitials());
    }

    private void submit() {
        String name = String.valueOf(binding.etName.getText()).trim();
        if (Ui.check(binding.tilName, !name.isEmpty(), R.string.error_name)) {
            deleting = false;
            Ui.showMessage(binding.message, null, true);
            Ui.hideKeyboard(requireActivity(), binding.etName);
            viewModel.updateName(name);
        }
    }

    /** Asks once more, since deleting cannot be undone. */
    private void confirmDelete() {
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_account)
                .setMessage(R.string.delete_account_google)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete_forever, (d, which) -> {
                    deleting = true;
                    viewModel.deleteAccount();
                })
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(
                ContextCompat.getColor(requireContext(), R.color.error)));
        dialog.show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
