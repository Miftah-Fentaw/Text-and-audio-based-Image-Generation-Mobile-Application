package com.project.imagegeneration.presentation.view;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.project.imagegeneration.BuildConfig;
import com.project.imagegeneration.R;
import com.project.imagegeneration.databinding.ActivityMainBinding;
import com.project.imagegeneration.databinding.NavHeaderBinding;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.model.ImageStyle;
import com.project.imagegeneration.domain.model.User;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.presentation.view.about.AboutFragment;
import com.project.imagegeneration.presentation.view.auth.AuthActivity;
import com.project.imagegeneration.presentation.view.create.CreateFragment;
import com.project.imagegeneration.presentation.view.creations.CreationFragment;
import com.project.imagegeneration.presentation.view.creations.GalleryFragment;
import com.project.imagegeneration.presentation.view.home.HomeFragment;
import com.project.imagegeneration.presentation.view.ideas.ExploreFragment;
import com.project.imagegeneration.presentation.view.ideas.SavedIdeasFragment;
import com.project.imagegeneration.presentation.view.intro.IntroActivity;
import com.project.imagegeneration.presentation.view.profile.ProfileFragment;
import com.project.imagegeneration.presentation.view.settings.SettingsFragment;
import com.project.imagegeneration.presentation.viewmodel.ImageGenerationViewModel;
import com.project.imagegeneration.util.ServiceLocator;

import java.util.EnumMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity implements Navigator {

    private static final String STATE_TAB = "tab";

    private ActivityMainBinding binding;
    private ImageGenerationViewModel generation;
    private final Map<Tab, View> tabViews = new EnumMap<>(Tab.class);
    private Tab currentTab = Tab.HOME;
    private final ActivityResultLauncher<String> localNetworkPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                // Without it, requests fail with a message of their own
            });

    /** Closes the menu, or returns from another tab to home. Screens on top of a tab are popped by the fragment manager. */
    private final OnBackPressedCallback backCallback = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                binding.drawerLayout.closeDrawers();
            } else {
                selectTab(Tab.HOME);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        User user = ServiceLocator.auth().getCurrentUser();
        if (user == null) {
            openAuth();
            return;
        }
        ServiceLocator.library().open(user.getId());
        generation = new ViewModelProvider(this).get(ImageGenerationViewModel.class);

        WindowCompat.enableEdgeToEdge(getWindow());
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(false);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightNavigationBars(false);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setUpInsets();
        setUpTabs();
        setUpMenu();
        getOnBackPressedDispatcher().addCallback(this, backCallback);
        getSupportFragmentManager().addOnBackStackChangedListener(this::updateBackCallback);

        if (savedInstanceState == null) {
            selectTab(Tab.HOME);
            requestLocalNetwork();
        } else {
            currentTab = Tab.valueOf(savedInstanceState.getString(STATE_TAB, Tab.HOME.name()));
            updateTabs();
        }
        generation.getGenerationState().observe(this, this::announceResult);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_TAB, currentTab.name());
    }

    /** A development server is on the local network, which Android 17 keeps apps away from until the user agrees. */
    private void requestLocalNetwork() {
        if (BuildConfig.DEBUG && Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN
                && ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_LOCAL_NETWORK)
                != PackageManager.PERMISSION_GRANTED) {
            localNetworkPermission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK);
        }
    }

    private void setUpInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            boolean keyboardOpen = insets.isVisible(WindowInsetsCompat.Type.ime());
            int keyboardHeight = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            Ui.show(binding.bottomBar, !keyboardOpen);
            Ui.show(binding.navCreate, !keyboardOpen);
            binding.bottomBar.setPadding(0, 0, 0, bars.bottom);
            v.setPadding(bars.left, 0, bars.right, keyboardOpen ? keyboardHeight : 0);
            return insets;
        });
    }

    private void setUpTabs() {
        tabViews.put(Tab.HOME, binding.navHome);
        tabViews.put(Tab.EXPLORE, binding.navExplore);
        tabViews.put(Tab.CREATE, binding.navCreate);
        tabViews.put(Tab.GALLERY, binding.navGallery);
        tabViews.put(Tab.PROFILE, binding.navProfile);
        for (Map.Entry<Tab, View> entry : tabViews.entrySet()) {
            entry.getValue().setOnClickListener(v -> selectTab(entry.getKey()));
        }
    }

    private void setUpMenu() {
        Ui.padTop(NavHeaderBinding.bind(binding.navView.getHeaderView(0)).navHeader);
        binding.navView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            binding.drawerLayout.closeDrawers();
            if (id == R.id.nav_drawer_gallery) {
                selectTab(Tab.GALLERY);
            } else if (id == R.id.nav_drawer_ideas) {
                open(new SavedIdeasFragment());
            } else if (id == R.id.nav_drawer_how) {
                IntroActivity.open(this);
            } else if (id == R.id.nav_drawer_settings) {
                open(new SettingsFragment());
            } else if (id == R.id.nav_drawer_about) {
                open(new AboutFragment());
            } else if (id == R.id.nav_drawer_signout) {
                confirmSignOut();
            }
            return false;
        });
        binding.drawerLayout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            @Override
            public void onDrawerStateChanged(int newState) {
                // Also when the menu is pulled in from the edge, without openMenu
                if (newState != DrawerLayout.STATE_IDLE) {
                    showUserInMenu();
                }
            }

            @Override
            public void onDrawerOpened(@NonNull View drawerView) {
                updateBackCallback();
            }

            @Override
            public void onDrawerClosed(@NonNull View drawerView) {
                updateBackCallback();
            }
        });
    }

    private void showUserInMenu() {
        User user = ServiceLocator.auth().getCurrentUser();
        if (user != null) {
            NavHeaderBinding header = NavHeaderBinding.bind(binding.navView.getHeaderView(0));
            header.navHeaderName.setText(user.getName());
            header.navHeaderEmail.setText(user.getEmail());
        }
    }

    /** The create screen shows its own results. This is for people who looked around while they waited. */
    private void announceResult(UiState<HistoryItem> state) {
        if (getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment) instanceof CreateFragment) {
            return;
        }
        if (state.getStatus() == UiState.Status.SUCCESS) {
            HistoryItem creation = state.getData();
            generation.reset();
            Ui.message(binding.main, R.string.image_ready, Snackbar.LENGTH_INDEFINITE)
                    .setAction(R.string.view, v -> open(CreationFragment.newInstance(creation)))
                    .show();
        } else if (state.getStatus() == UiState.Status.ERROR) {
            Ui.message(binding.main, R.string.image_not_ready, Snackbar.LENGTH_LONG)
                    .setAction(R.string.view, v -> selectTab(Tab.CREATE))
                    .show();
        }
    }

    @Override
    public void selectTab(Tab tab) {
        showTab(tab, createTab(tab));
    }

    @Override
    public void openTyping(@Nullable String prompt, @Nullable ImageStyle style) {
        if (prompt != null) {
            generation.setDraft(prompt);
        }
        if (style != null) {
            generation.setStyle(style);
        }
        generation.setSpeaking(false);
        // With a prompt already there, reading it comes before typing
        showTab(Tab.CREATE, CreateFragment.newInstance(generation.getDraft().isEmpty()));
    }

    @Override
    public void openSpeaking() {
        generation.setSpeaking(true);
        selectTab(Tab.CREATE);
    }

    @Override
    public void open(Fragment screen) {
        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out,
                        android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.nav_host_fragment, screen)
                .addToBackStack(null)
                .commit();
    }

    @Override
    public void openMenu() {
        binding.drawerLayout.openDrawer(GravityCompat.START);
    }

    @Override
    public void confirmSignOut() {
        new MaterialAlertDialogBuilder(this)
                .setMessage(R.string.sign_out_question)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.sign_out, (dialog, which) -> {
                    ServiceLocator.auth().signOut();
                    openAuth();
                })
                .show();
    }

    private void openAuth() {
        startActivity(new Intent(this, AuthActivity.class));
        finish();
    }

    private Fragment createTab(Tab tab) {
        switch (tab) {
            case EXPLORE:
                return new ExploreFragment();
            case CREATE:
                return CreateFragment.newInstance(false);
            case GALLERY:
                return new GalleryFragment();
            case PROFILE:
                return new ProfileFragment();
            default:
                return new HomeFragment();
        }
    }

    private void showTab(Tab tab, Fragment fragment) {
        currentTab = tab;
        FragmentManager fragments = getSupportFragmentManager();
        fragments.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        fragments.beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.nav_host_fragment, fragment)
                .commit();
        updateTabs();
    }

    private void updateTabs() {
        for (Map.Entry<Tab, View> entry : tabViews.entrySet()) {
            entry.getValue().setSelected(entry.getKey() == currentTab);
        }
        updateBackCallback();
    }

    private void updateBackCallback() {
        boolean menuOpen = binding.drawerLayout.isDrawerOpen(GravityCompat.START);
        boolean onTabRoot = getSupportFragmentManager().getBackStackEntryCount() == 0;
        backCallback.setEnabled(menuOpen || (onTabRoot && currentTab != Tab.HOME));
    }
}
