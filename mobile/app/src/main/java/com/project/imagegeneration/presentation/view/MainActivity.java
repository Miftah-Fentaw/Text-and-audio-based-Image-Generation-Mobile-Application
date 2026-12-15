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
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.project.imagegeneration.BuildConfig;
import com.project.imagegeneration.R;
import com.project.imagegeneration.data.api.SessionEvents;
import com.project.imagegeneration.data.local.AppPreferences;
import com.project.imagegeneration.databinding.ActivityMainBinding;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.model.ImageStyle;
import com.project.imagegeneration.domain.model.User;
import com.project.imagegeneration.domain.repository.AuthRepository;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.presentation.view.auth.AuthActivity;
import com.project.imagegeneration.presentation.view.create.CreateFragment;
import com.project.imagegeneration.presentation.view.creations.CreationFragment;
import com.project.imagegeneration.presentation.view.creations.GalleryFragment;
import com.project.imagegeneration.presentation.view.home.HomeFragment;
import com.project.imagegeneration.presentation.view.ideas.ExploreFragment;
import com.project.imagegeneration.presentation.view.profile.ProfileFragment;
import com.project.imagegeneration.presentation.viewmodel.ImageGenerationViewModel;
import com.project.imagegeneration.util.ServiceLocator;

import java.util.EnumMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity implements Navigator {

    /** Set by the notification of a finished image. */
    public static final String EXTRA_CREATION_ID = "creation_id";

    private static final String STATE_TAB = "tab";

    private ActivityMainBinding binding;
    private ImageGenerationViewModel generation;
    private AppPreferences preferences;
    private final Map<Tab, View> tabViews = new EnumMap<>(Tab.class);
    private Tab currentTab = Tab.HOME;
    private boolean leaving;

    private final ActivityResultLauncher<String> localNetworkPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                // Without it, requests fail with a message of their own
            });
    private final ActivityResultLauncher<String> notificationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) {
                    preferences.setNotifyEnabled(false);
                }
            });

    /** Returns from another tab to home. Screens on top of a tab are popped by the fragment manager. */
    private final OnBackPressedCallback backCallback = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            selectTab(Tab.HOME);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        User user = ServiceLocator.auth().getCurrentUser();
        if (user == null) {
            leave(false);
            return;
        }
        preferences = ServiceLocator.preferences();
        ServiceLocator.library().open(user.getId());
        generation = new ViewModelProvider(this).get(ImageGenerationViewModel.class);

        Ui.goEdgeToEdge(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setUpInsets();
        setUpTabs();
        getOnBackPressedDispatcher().addCallback(this, backCallback);
        getSupportFragmentManager().addOnBackStackChangedListener(this::updateBackCallback);

        if (savedInstanceState == null) {
            selectTab(Tab.HOME);
            requestLocalNetwork();
            handleIntent(getIntent());
            refreshAccount();
        } else {
            currentTab = Tab.valueOf(savedInstanceState.getString(STATE_TAB, Tab.HOME.name()));
            updateTabs();
        }
        generation.getState().observe(this, this::onGenerationChanged);
        SessionEvents.expired().observe(this, expired -> {
            if (Boolean.TRUE.equals(expired)) {
                SessionEvents.handled();
                leave(true);
            }
        });
    }

    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (binding != null) {
            handleIntent(intent);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_TAB, currentTab.name());
    }

    /** A notification was tapped. */
    private void handleIntent(Intent intent) {
        String creationId = intent.getStringExtra(EXTRA_CREATION_ID);
        if (creationId != null) {
            intent.removeExtra(EXTRA_CREATION_ID);
            generation.reset();
            selectTab(Tab.GALLERY);
            openCreation(creationId);
        } else if (stateIs(UiState.Status.ERROR)) {
            selectTab(Tab.CREATE);
        }
    }

    /** Picks up changes made to the account on another phone. Nothing is shown when it fails. */
    private void refreshAccount() {
        ServiceLocator.auth().refresh(new AuthRepository.Callback() {
            @Override
            public void onSuccess(@Nullable User user) {
            }

            @Override
            public void onError(String errorMessage) {
            }
        });
    }

    /** A development server is on the local network, which Android 17 keeps apps away from until the user agrees. */
    private void requestLocalNetwork() {
        if (BuildConfig.DEBUG && Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN
                && ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_LOCAL_NETWORK)
                != PackageManager.PERMISSION_GRANTED) {
            localNetworkPermission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK);
        }
    }

    /** Asked once, the first time an image is made, when it is clear what the notifications are for. */
    private void askForNotifications() {
        if (preferences.hasAskedForNotifications()) {
            return;
        }
        preferences.setAskedForNotifications();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private void setUpInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            boolean keyboardOpen = insets.isVisible(WindowInsetsCompat.Type.ime());
            int keyboardHeight = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            Ui.show(binding.bottomBar, !keyboardOpen);
            binding.bottomBar.setPadding(binding.bottomBar.getPaddingLeft(), 0,
                    binding.bottomBar.getPaddingRight(), bars.bottom);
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
            entry.getValue().setOnClickListener(v -> {
                if (entry.getKey() == currentTab && getSupportFragmentManager().getBackStackEntryCount() == 0) {
                    return;
                }
                v.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
                selectTab(entry.getKey());
            });
        }
    }

    private void onGenerationChanged(UiState<HistoryItem> state) {
        boolean working = state.getStatus() == UiState.Status.LOADING;
        Ui.fade(binding.createProgress, working);
        if (working) {
            askForNotifications();
            return;
        }
        announceResult(state);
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
                    .setAction(R.string.view, v -> openCreation(creation.getId()))
                    .show();
        } else if (state.getStatus() == UiState.Status.ERROR) {
            Ui.message(binding.main, R.string.image_not_ready, Snackbar.LENGTH_LONG)
                    .setAction(R.string.view, v -> selectTab(Tab.CREATE))
                    .show();
        }
    }

    private boolean stateIs(UiState.Status status) {
        UiState<HistoryItem> state = generation.getState().getValue();
        return state != null && state.getStatus() == status;
    }

    @Override
    public void selectTab(Tab tab) {
        showTab(tab, createTab(tab));
    }

    @Override
    public void openTyping(@Nullable String prompt, @Nullable ImageStyle style) {
        if (prompt != null) {
            generation.setDraft(prompt, false);
        }
        if (style != null) {
            generation.setStyle(style);
        }
        // With a prompt already there, reading it comes before typing
        showTab(Tab.CREATE, CreateFragment.newInstance(generation.getDraft().trim().isEmpty()
                ? CreateFragment.START_TYPING : CreateFragment.START_NONE));
    }

    @Override
    public void openSpeaking() {
        showTab(Tab.CREATE, CreateFragment.newInstance(CreateFragment.START_SPEAKING));
    }

    @Override
    public void open(Fragment screen) {
        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.screen_enter, R.anim.screen_exit,
                        R.anim.screen_pop_enter, R.anim.screen_pop_exit)
                .replace(R.id.nav_host_fragment, screen)
                .addToBackStack(null)
                .commit();
    }

    @Override
    public void openCreation(String creationId) {
        open(CreationFragment.newInstance(creationId));
    }

    @Override
    public void confirmSignOut() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.sign_out_question)
                .setMessage(R.string.sign_out_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.sign_out, (dialog, which) -> {
                    generation.cancel();
                    ServiceLocator.auth().signOut();
                    leave(false);
                })
                .show();
    }

    @Override
    public void leave(boolean sessionEnded) {
        if (leaving) {
            return;
        }
        leaving = true;
        if (sessionEnded) {
            ServiceLocator.auth().signOut();
        }
        Notifications.cancel(this);
        AuthActivity.open(this, sessionEnded);
        finish();
    }

    private Fragment createTab(Tab tab) {
        switch (tab) {
            case EXPLORE:
                return new ExploreFragment();
            case CREATE:
                return CreateFragment.newInstance(CreateFragment.START_NONE);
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
                .setCustomAnimations(R.anim.tab_enter, R.anim.tab_exit)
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
        boolean onTabRoot = getSupportFragmentManager().getBackStackEntryCount() == 0;
        backCallback.setEnabled(onTabRoot && currentTab != Tab.HOME);
    }
}
