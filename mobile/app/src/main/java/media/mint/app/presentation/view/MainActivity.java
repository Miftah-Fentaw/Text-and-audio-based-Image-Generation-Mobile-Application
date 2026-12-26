package media.mint.app.presentation.view;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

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
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import media.mint.app.BuildConfig;
import media.mint.app.R;
import media.mint.app.data.api.SessionEvents;
import media.mint.app.data.auth.GoogleSignIn;
import media.mint.app.data.local.AppPreferences;
import media.mint.app.databinding.ActivityMainBinding;
import media.mint.app.databinding.ViewDrawerHeaderBinding;
import media.mint.app.domain.model.HistoryItem;
import media.mint.app.domain.model.Idea;
import media.mint.app.domain.model.ImageStyle;
import media.mint.app.domain.model.User;
import media.mint.app.domain.repository.AuthRepository;
import media.mint.app.presentation.state.UiState;
import media.mint.app.presentation.view.about.AboutFragment;
import media.mint.app.presentation.view.activity.ActivityFragment;
import media.mint.app.presentation.view.auth.AuthActivity;
import media.mint.app.presentation.view.create.CreateFragment;
import media.mint.app.presentation.view.creations.CreationFragment;
import media.mint.app.presentation.view.creations.GalleryFragment;
import media.mint.app.presentation.view.explore.CreatorFragment;
import media.mint.app.presentation.view.explore.ReportedFragment;
import media.mint.app.presentation.view.home.HomeFragment;
import media.mint.app.presentation.view.ideas.ExploreFragment;
import media.mint.app.presentation.view.ideas.SavedIdeasFragment;
import media.mint.app.presentation.view.models.ModelsFragment;
import media.mint.app.presentation.view.onboarding.OnboardingActivity;
import media.mint.app.presentation.view.profile.ProfileFragment;
import media.mint.app.presentation.view.prompts.PromptsFragment;
import media.mint.app.presentation.view.settings.SettingsFragment;
import media.mint.app.presentation.view.styles.StylesFragment;
import media.mint.app.presentation.view.tools.DailyPromptFragment;
import media.mint.app.presentation.view.tools.ShapesFragment;
import media.mint.app.presentation.view.tools.StatsFragment;
import media.mint.app.presentation.view.tools.TipsFragment;
import media.mint.app.presentation.view.tools.ToolsFragment;
import media.mint.app.presentation.viewmodel.ImageGenerationViewModel;
import media.mint.app.util.ServiceLocator;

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
    private final Map<Tab, View> tabIcons = new EnumMap<>(Tab.class);
    private NavBarMotion navBar;
    private ViewDrawerHeaderBinding drawerHeader;
    private Tab currentTab = Tab.HOME;
    private boolean leaving;
    /** Whose library is open */
    @Nullable
    private String signedInId;
    /** Runs once the side menu has closed, so the next screen does not move while it slides away. */
    @Nullable
    private Runnable afterDrawer;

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

    /** Closes the side menu. Added last, so it comes first. */
    private final OnBackPressedCallback drawerBackCallback = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
        }
    };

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
        signedInId = user.getId();
        ServiceLocator.library().open(user.getId());
        generation = new ViewModelProvider(this).get(ImageGenerationViewModel.class);

        Ui.goEdgeToEdge(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        navBar = new NavBarMotion(binding, tabViews, tabIcons);
        setUpInsets();
        setUpTabs();
        setUpDrawer(user);
        getOnBackPressedDispatcher().addCallback(this, backCallback);
        getOnBackPressedDispatcher().addCallback(this, drawerBackCallback);
        getSupportFragmentManager().addOnBackStackChangedListener(this::updateBackCallback);

        ConnectionBanner.attach(binding.connection, this);
        if (savedInstanceState == null) {
            String kept = preferences.takeKeptPrompt(user.getId());
            if (generation.getDraft().isEmpty()) {
                generation.setDraft(kept, false);
            }
            selectTab(Tab.HOME);
            requestLocalNetwork();
            handleIntent(getIntent());
            refreshAccount();
        } else {
            currentTab = Tab.valueOf(savedInstanceState.getString(STATE_TAB, Tab.HOME.name()));
            updateTabs();
        }
        generation.getState().observe(this, this::onGenerationChanged);
        // A heart, a saved idea or a share the server refused is undone, and said once here
        ServiceLocator.library().getProblem().observe(this, problem -> {
            if (problem != null) {
                Ui.message(binding.main, problem, Snackbar.LENGTH_LONG).show();
                ServiceLocator.library().problemShown();
            }
        });
        Ui.onReconnect(this, this::refreshAccount);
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

    /** Brings the account and the library up to date with the server. Nothing is shown when it fails. */
    private void refreshAccount() {
        ServiceLocator.library().sync(null);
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
        tabViews.put(Tab.TOOLS, binding.navTools);
        tabIcons.put(Tab.HOME, binding.navHomeIcon);
        tabIcons.put(Tab.EXPLORE, binding.navExploreIcon);
        tabIcons.put(Tab.CREATE, binding.navCreate);
        tabIcons.put(Tab.GALLERY, binding.navGalleryIcon);
        tabIcons.put(Tab.TOOLS, binding.navToolsIcon);
        for (Map.Entry<Tab, View> entry : tabViews.entrySet()) {
            entry.getValue().setOnClickListener(v -> {
                if (entry.getKey() == currentTab && getSupportFragmentManager().getBackStackEntryCount() == 0) {
                    return;
                }
                v.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
                selectTab(entry.getKey());
            });
        }
        // The indicator finds its place once the bar has a size, and again if the size changes
        binding.navItems.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol) {
                navBar.moveTo(currentTab, false);
            }
        });
    }

    private void setUpDrawer(User user) {
        binding.drawerLayout.setScrimColor(ContextCompat.getColor(this, R.color.drawer_scrim));
        drawerHeader = ViewDrawerHeaderBinding.bind(binding.drawer.getHeaderView(0));
        Ui.padTop(drawerHeader.getRoot());
        for (TextView count : new TextView[]{drawerHeader.drawerImages, drawerHeader.drawerFavorites, drawerHeader.drawerSpoken}) {
            Ui.shrinkStartIcon(count, 16);
        }
        drawerHeader.drawerAvatar.setUser(user);
        drawerHeader.drawerName.setText(user.getName());
        drawerHeader.drawerEmail.setText(user.getEmail());
        drawerHeader.drawerAccount.setContentDescription(getString(R.string.open_profile));
        drawerHeader.drawerAccount.setOnClickListener(v -> fromDrawer(() -> open(new ProfileFragment())));
        ServiceLocator.library().getCreations().observe(this, items -> {
            int spoken = 0;
            for (HistoryItem item : items) {
                if (item.isFromVoice()) {
                    spoken++;
                }
            }
            drawerHeader.drawerImages.setText(String.valueOf(items.size()));
            drawerHeader.drawerImages.setContentDescription(
                    getResources().getQuantityString(R.plurals.image_count, items.size(), items.size()));
            drawerHeader.drawerSpoken.setText(String.valueOf(spoken));
            drawerHeader.drawerSpoken.setContentDescription(
                    getResources().getQuantityString(R.plurals.spoken_count, spoken, spoken));
        });
        ServiceLocator.library().getFavorites().observe(this, favorites -> {
            drawerHeader.drawerFavorites.setText(String.valueOf(favorites.size()));
            drawerHeader.drawerFavorites.setContentDescription(
                    getResources().getQuantityString(R.plurals.favorite_count, favorites.size(), favorites.size()));
        });

        binding.drawer.setNavigationItemSelectedListener(item -> {
            Runnable action = drawerAction(item);
            if (action == null) {
                return false;
            }
            fromDrawer(action);
            // Each item opens a screen over the tab, so none stays marked
            return false;
        });
        binding.drawerLayout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            @Override
            public void onDrawerOpened(@NonNull View drawerView) {
                drawerBackCallback.setEnabled(true);
            }

            @Override
            public void onDrawerClosed(@NonNull View drawerView) {
                drawerBackCallback.setEnabled(false);
                Runnable action = afterDrawer;
                afterDrawer = null;
                if (action != null) {
                    action.run();
                }
            }
        });
    }

    @Nullable
    private Runnable drawerAction(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.drawer_my_page) {
            return this::openMyPage;
        } else if (id == R.id.drawer_activity) {
            return () -> open(new ActivityFragment());
        } else if (id == R.id.drawer_favorites) {
            return () -> open(GalleryFragment.showing(GalleryFragment.FILTER_FAVORITES));
        } else if (id == R.id.drawer_prompts) {
            return () -> open(new PromptsFragment());
        } else if (id == R.id.drawer_ideas) {
            return () -> open(new SavedIdeasFragment());
        } else if (id == R.id.drawer_stats) {
            return () -> open(new StatsFragment());
        } else if (id == R.id.drawer_daily) {
            return () -> open(new DailyPromptFragment());
        } else if (id == R.id.drawer_tips) {
            return () -> open(new TipsFragment());
        } else if (id == R.id.drawer_styles) {
            return () -> open(new StylesFragment());
        } else if (id == R.id.drawer_shapes) {
            return () -> open(new ShapesFragment());
        } else if (id == R.id.drawer_models) {
            return () -> open(new ModelsFragment());
        } else if (id == R.id.drawer_reported) {
            return () -> open(new ReportedFragment());
        } else if (id == R.id.drawer_settings) {
            return () -> open(new SettingsFragment());
        } else if (id == R.id.drawer_how) {
            return () -> OnboardingActivity.replay(this);
        } else if (id == R.id.drawer_about) {
            return () -> open(new AboutFragment());
        } else if (id == R.id.drawer_sign_out) {
            return this::confirmSignOut;
        }
        return null;
    }

    /** The user's shared images as everyone sees them in Explore. */
    private void openMyPage() {
        User me = ServiceLocator.auth().getCurrentUser();
        if (me != null) {
            open(CreatorFragment.newInstance(me.getId(), me.getName()));
        }
    }

    private void fromDrawer(Runnable action) {
        if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
            afterDrawer = action;
            binding.drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            action.run();
        }
    }

    @Override
    public void openDrawer() {
        binding.drawerLayout.openDrawer(GravityCompat.START);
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
    public void openIdea(Idea idea) {
        generation.setRatio(idea.getAspectRatio());
        openTyping(idea.getPrompt(), idea.getStyle());
    }

    @Override
    public void openSpeaking() {
        showTab(Tab.CREATE, CreateFragment.newInstance(CreateFragment.START_SPEAKING));
    }

    @Override
    public void open(Fragment screen) {
        Motion.push(screen, currentScreen());
        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.nav_host_fragment, screen)
                .addToBackStack(null)
                .commit();
    }

    @Override
    public void openCreation(String creationId) {
        open(CreationFragment.newInstance(creationId));
    }

    @Override
    public void openCreation(String creationId, View from) {
        String name = ViewCompat.getTransitionName(from);
        if (name == null) {
            openCreation(creationId);
            return;
        }
        Fragment screen = CreationFragment.newInstance(creationId);
        Motion.grow(screen, currentScreen());
        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .addSharedElement(from, name)
                .replace(R.id.nav_host_fragment, screen)
                .addToBackStack(null)
                .commit();
    }

    @Nullable
    private Fragment currentScreen() {
        return getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment);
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
            // Signing in again brings the user back to what they were writing
            if (signedInId != null && !generation.getDraft().trim().isEmpty()) {
                preferences.keepPrompt(signedInId, generation.getDraft());
            }
            ServiceLocator.auth().signOut();
        }
        // The server keeps the library; the copy on this phone goes, so the next person can't see it
        if (signedInId != null) {
            ServiceLocator.library().forget(signedInId);
        }
        Notifications.cancel(this);
        // Google offers the account picker again next time
        GoogleSignIn.signOut(this);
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
            case TOOLS:
                return new ToolsFragment();
            default:
                return new HomeFragment();
        }
    }

    private void showTab(Tab tab, Fragment fragment) {
        currentTab = tab;
        FragmentManager fragments = getSupportFragmentManager();
        fragments.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        Motion.tab(fragment, currentScreen());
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
        navBar.moveTo(currentTab, binding.navItems.isLaidOut());
        updateBackCallback();
    }

    private void updateBackCallback() {
        boolean onTabRoot = getSupportFragmentManager().getBackStackEntryCount() == 0;
        backCallback.setEnabled(onTabRoot && currentTab != Tab.HOME);
        // The side menu slides in from the edge only on a tab, where there is nothing to go back to
        binding.drawerLayout.setDrawerLockMode(onTabRoot
                ? DrawerLayout.LOCK_MODE_UNLOCKED : DrawerLayout.LOCK_MODE_LOCKED_CLOSED);
    }
}
