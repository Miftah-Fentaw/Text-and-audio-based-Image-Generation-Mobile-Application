package com.project.imagegeneration.presentation.view.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.project.imagegeneration.BuildConfig;
import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.FragmentProfileBinding;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.model.User;
import com.project.imagegeneration.domain.repository.AuthRepository;
import com.project.imagegeneration.domain.repository.LibraryRepository;
import com.project.imagegeneration.presentation.view.Navigator;
import com.project.imagegeneration.presentation.view.Rows;
import com.project.imagegeneration.presentation.view.Ui;
import com.project.imagegeneration.presentation.view.about.AboutFragment;
import com.project.imagegeneration.presentation.view.creations.GalleryFragment;
import com.project.imagegeneration.presentation.view.ideas.SavedIdeasFragment;
import com.project.imagegeneration.presentation.view.onboarding.OnboardingActivity;
import com.project.imagegeneration.presentation.view.settings.SettingsFragment;
import com.project.imagegeneration.util.ServiceLocator;

/** The account, a count of what was made, and the way to settings and help. */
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
        AuthRepository auth = ServiceLocator.auth();
        LibraryRepository library = ServiceLocator.library();
        Ui.padTop(binding.top);

        User user = auth.getCurrentUser();
        if (user != null) {
            binding.avatar.setText(user.getInitials());
            binding.name.setText(user.getName());
            binding.email.setText(user.getEmail());
        }
        boolean onServer = auth.isOnServer();
        binding.accountPlace.setText(onServer ? R.string.account_on_server : R.string.account_on_phone);
        binding.accountPlace.setCompoundDrawablesRelativeWithIntrinsicBounds(
                onServer ? R.drawable.ic_cloud : R.drawable.ic_lock, 0, 0, 0);
        binding.btnEdit.setOnClickListener(v -> navigator.open(new EditProfileFragment()));
        binding.btnSettings.setOnClickListener(v -> navigator.open(new SettingsFragment()));

        library.getCreations().observe(getViewLifecycleOwner(), items -> {
            int spoken = 0;
            for (HistoryItem item : items) {
                if (item.isFromVoice()) {
                    spoken++;
                }
            }
            binding.countImages.setText(String.valueOf(items.size()));
            binding.countVoice.setText(String.valueOf(spoken));
        });
        library.getFavorites().observe(getViewLifecycleOwner(),
                favorites -> binding.countFavorites.setText(String.valueOf(favorites.size())));
        binding.statImages.setOnClickListener(v -> navigator.selectTab(Navigator.Tab.GALLERY));
        binding.statVoice.setOnClickListener(v -> navigator.open(GalleryFragment.showing(GalleryFragment.FILTER_VOICE)));
        binding.statFavorites.setOnClickListener(v -> navigator.open(GalleryFragment.showing(GalleryFragment.FILTER_FAVORITES)));

        Rows.link(binding.rowGallery, R.drawable.ic_image, R.string.gallery, null,
                () -> navigator.selectTab(Navigator.Tab.GALLERY));
        Rows.link(binding.rowFavorites, R.drawable.ic_heart, R.string.favorites, null,
                () -> navigator.open(GalleryFragment.showing(GalleryFragment.FILTER_FAVORITES)));
        Rows.link(binding.rowIdeas, R.drawable.ic_sparkle, R.string.saved_ideas, null,
                () -> navigator.open(new SavedIdeasFragment()));
        Rows.link(binding.rowSettings, R.drawable.ic_settings, R.string.settings, null,
                () -> navigator.open(new SettingsFragment()));
        Rows.link(binding.rowHow, R.drawable.ic_play, R.string.how_it_works, null,
                () -> OnboardingActivity.replay(requireContext()));
        Rows.link(binding.rowAbout, R.drawable.ic_help, R.string.about, null,
                () -> navigator.open(new AboutFragment()));

        binding.btnSignOut.setOnClickListener(v -> navigator.confirmSignOut());
        binding.version.setText(getString(R.string.version, BuildConfig.VERSION_NAME));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
