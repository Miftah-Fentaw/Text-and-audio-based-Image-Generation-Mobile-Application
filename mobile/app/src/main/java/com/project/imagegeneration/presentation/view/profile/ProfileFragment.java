package com.project.imagegeneration.presentation.view.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.PluralsRes;
import androidx.fragment.app.Fragment;

import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentProfileBinding;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.model.User;
import com.project.imagegeneration.domain.repository.LibraryRepository;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.view.about.AboutFragment;
import com.project.imagegeneration.presentation.view.ideas.SavedIdeasFragment;
import com.project.imagegeneration.presentation.view.intro.IntroActivity;
import com.project.imagegeneration.presentation.view.settings.SettingsFragment;
import com.project.imagegeneration.util.ServiceLocator;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Navigator navigator = Navigator.from(this);
        Ui.setUpTabHeader(binding.header, R.string.nav_profile);

        User user = ServiceLocator.auth().getCurrentUser();
        binding.avatar.setText(user.getInitials());
        binding.userName.setText(user.getName());
        binding.userEmail.setText(user.getEmail());

        LibraryRepository library = ServiceLocator.library();
        library.getCreations().observe(getViewLifecycleOwner(), items -> {
            int spoken = 0;
            for (HistoryItem item : items) {
                spoken += item.isFromVoice() ? 1 : 0;
            }
            showCount(binding.countImages, binding.labelImages, R.plurals.count_images, items.size());
            showCount(binding.countSpoken, binding.labelSpoken, R.plurals.count_spoken, spoken);
        });
        library.getSavedIdeas().observe(getViewLifecycleOwner(), ideas ->
                showCount(binding.countIdeas, binding.labelIdeas, R.plurals.count_ideas, ideas.size()));

        binding.statImages.setOnClickListener(v -> navigator.selectTab(Navigator.Tab.GALLERY));
        binding.statSpoken.setOnClickListener(v -> navigator.selectTab(Navigator.Tab.GALLERY));
        binding.statIdeas.setOnClickListener(v -> navigator.open(new SavedIdeasFragment()));
        binding.rowEdit.setOnClickListener(v -> navigator.open(new EditProfileFragment()));
        binding.rowGallery.setOnClickListener(v -> navigator.selectTab(Navigator.Tab.GALLERY));
        binding.rowIdeas.setOnClickListener(v -> navigator.open(new SavedIdeasFragment()));
        binding.rowSettings.setOnClickListener(v -> navigator.open(new SettingsFragment()));
        binding.rowHow.setOnClickListener(v -> IntroActivity.open(requireContext()));
        binding.rowAbout.setOnClickListener(v -> navigator.open(new AboutFragment()));
        binding.btnSignOut.setOnClickListener(v -> navigator.confirmSignOut());
    }

    private void showCount(TextView number, TextView label, @PluralsRes int text, int count) {
        number.setText(String.valueOf(count));
        label.setText(getResources().getQuantityText(text, count));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
