package com.project.imagegeneration.presentation.view.settings;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.project.imagegeneration.BuildConfig;
import com.project.imagegeneration.R;
import com.project.imagegeneration.data.local.AppPreferences;
import com.project.imagegeneration.databinding.FragmentSettingsBinding;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.view.about.AboutFragment;
import com.project.imagegeneration.presentation.view.legal.LegalActivity;
import com.project.imagegeneration.util.ServiceLocator;

public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Ui.setUpHeader(this, binding.header, R.string.settings);

        binding.rowClear.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setMessage(R.string.clear_creations_question)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.clear, (dialog, which) -> {
                    ServiceLocator.library().clearCreations();
                    Ui.message(binding.getRoot(), R.string.creations_cleared, Snackbar.LENGTH_SHORT).show();
                })
                .show());
        binding.rowPrivacy.setOnClickListener(v -> LegalActivity.openPrivacy(requireContext()));
        binding.rowTerms.setOnClickListener(v -> LegalActivity.openTerms(requireContext()));
        binding.rowAbout.setOnClickListener(v -> Navigator.from(this).open(new AboutFragment()));
        binding.version.setText(getString(R.string.version, BuildConfig.VERSION_NAME));
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        // Set up after the switch has been restored, so restoring it does not count as a change
        AppPreferences preferences = ServiceLocator.preferences();
        binding.switchDarkMode.setChecked(preferences.isDarkMode());
        binding.switchDarkMode.setOnCheckedChangeListener((button, checked) -> preferences.setDarkMode(checked));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
