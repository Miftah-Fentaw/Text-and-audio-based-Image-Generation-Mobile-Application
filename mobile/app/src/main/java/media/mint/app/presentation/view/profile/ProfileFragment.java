package media.mint.app.presentation.view.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.TooltipCompat;
import androidx.fragment.app.Fragment;

import media.mint.app.BuildConfig;
import media.mint.app.R;
import media.mint.app.databinding.FragmentProfileBinding;
import media.mint.app.domain.model.HistoryItem;
import media.mint.app.domain.model.User;
import media.mint.app.domain.repository.AuthRepository;
import media.mint.app.domain.repository.LibraryRepository;
import media.mint.app.presentation.view.Navigator;
import media.mint.app.presentation.view.Rows;
import media.mint.app.presentation.view.Ui;
import media.mint.app.presentation.view.about.AboutFragment;
import media.mint.app.presentation.view.creations.GalleryFragment;
import media.mint.app.presentation.view.ideas.SavedIdeasFragment;
import media.mint.app.presentation.view.onboarding.OnboardingActivity;
import media.mint.app.presentation.view.prompts.PromptsFragment;
import media.mint.app.presentation.view.settings.SettingsFragment;
import media.mint.app.presentation.view.styles.StylesFragment;
import media.mint.app.presentation.view.tools.StatsFragment;
import media.mint.app.util.ServiceLocator;

/** The account, a count of what was made, and the way to settings and help. Opened from the avatar on home and the side menu. */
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
        Ui.setUpHeader(this, binding.header, R.string.profile);
        binding.header.btnAction.setImageResource(R.drawable.ic_settings);
        binding.header.btnAction.setContentDescription(getString(R.string.settings));
        TooltipCompat.setTooltipText(binding.header.btnAction, getString(R.string.settings));
        Ui.show(binding.header.btnAction, true);
        binding.header.btnAction.setOnClickListener(v -> navigator.open(new SettingsFragment()));

        User user = auth.getCurrentUser();
        if (user != null) {
            binding.avatar.setUser(user);
            binding.name.setText(user.getName());
            binding.email.setText(user.getEmail().isEmpty() ? getString(R.string.test_user) : user.getEmail());
            binding.accountPlace.setText(user.isAnonymous() ? R.string.account_test : R.string.account_google);
            binding.accountPlace.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    user.isAnonymous() ? R.drawable.ic_lock : R.drawable.ic_cloud, 0, 0, 0);
        }
        binding.btnEdit.setOnClickListener(v -> navigator.open(new EditProfileFragment()));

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
        Rows.link(binding.rowPrompts, R.drawable.ic_history, R.string.prompts_title, null,
                () -> navigator.open(new PromptsFragment()));
        Rows.link(binding.rowStyles, R.drawable.ic_palette, R.string.styles_title, null,
                () -> navigator.open(new StylesFragment()));
        Rows.link(binding.rowStats, R.drawable.ic_chart, R.string.stats_title, null,
                () -> navigator.open(new StatsFragment()));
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
