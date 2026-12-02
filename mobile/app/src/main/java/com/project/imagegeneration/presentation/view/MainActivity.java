package com.project.imagegeneration.presentation.view;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationView;
import com.project.imagegeneration.R;
import com.project.imagegeneration.presentation.view.about.AboutFragment;
import com.project.imagegeneration.presentation.view.auth.AuthActivity;
import com.project.imagegeneration.presentation.view.browse.BrowseFragment;
import com.project.imagegeneration.presentation.view.history.HistoryFragment;
import com.project.imagegeneration.presentation.view.home.HomeFragment;
import com.project.imagegeneration.presentation.view.onboarding.OnboardingActivity;
import com.project.imagegeneration.presentation.view.profile.ProfileFragment;
import com.project.imagegeneration.presentation.view.settings.SettingsFragment;

public class MainActivity extends AppCompatActivity {

    private DrawerLayout drawerLayout;
    private BottomNavigationView bottomNavigationView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Check if onboarding is completed; if not, launch OnboardingActivity
        boolean isOnboardingComplete = getSharedPreferences("app_prefs", MODE_PRIVATE).getBoolean("onboarding_complete", false);
        if (!isOnboardingComplete) {
            startActivity(new Intent(this, OnboardingActivity.class));
            finish();
            return;
        }

        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);

        drawerLayout = findViewById(R.id.drawer_layout);
        bottomNavigationView = findViewById(R.id.bottom_navigation);
        NavigationView navView = findViewById(R.id.nav_view);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
                return insets;
            });
        }

        // Default to HomeFragment
        if (savedInstanceState == null) {
            loadFragment(new HomeFragment());
            bottomNavigationView.setSelectedItemId(R.id.nav_home);
        }

        // Bottom Navigation Listener
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) {
                loadFragment(new HomeFragment());
                return true;
            } else if (itemId == R.id.nav_browse) {
                loadFragment(new BrowseFragment());
                return true;
            } else if (itemId == R.id.nav_history) {
                loadFragment(new HistoryFragment());
                return true;
            } else if (itemId == R.id.nav_profile) {
                loadFragment(new ProfileFragment());
                return true;
            }
            return false;
        });

        // Navigation Drawer Listener
        navView.setNavigationItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_drawer_home) {
                loadFragment(new HomeFragment());
                bottomNavigationView.setSelectedItemId(R.id.nav_home);
            } else if (itemId == R.id.nav_drawer_browse) {
                loadFragment(new BrowseFragment());
                bottomNavigationView.setSelectedItemId(R.id.nav_browse);
            } else if (itemId == R.id.nav_drawer_history) {
                loadFragment(new HistoryFragment());
                bottomNavigationView.setSelectedItemId(R.id.nav_history);
            } else if (itemId == R.id.nav_drawer_settings) {
                loadFragment(new SettingsFragment());
            } else if (itemId == R.id.nav_drawer_about) {
                loadFragment(new AboutFragment());
            } else if (itemId == R.id.nav_drawer_signout) {
                Toast.makeText(this, "Signed out", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, AuthActivity.class));
                finish();
            }

            drawerLayout.closeDrawers();
            return true;
        });
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.nav_host_fragment, fragment)
                .commit();
    }
}
