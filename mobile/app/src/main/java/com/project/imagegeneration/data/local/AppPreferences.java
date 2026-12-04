package com.project.imagegeneration.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

public class AppPreferences {

    private static final String ONBOARDING_COMPLETE = "onboarding_complete";
    private static final String DARK_MODE = "dark_mode";

    private final SharedPreferences preferences;

    public AppPreferences(Context context) {
        preferences = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
    }

    public boolean isOnboardingComplete() {
        return preferences.getBoolean(ONBOARDING_COMPLETE, false);
    }

    public void setOnboardingComplete() {
        preferences.edit().putBoolean(ONBOARDING_COMPLETE, true).apply();
    }

    public boolean isDarkMode() {
        return preferences.getBoolean(DARK_MODE, false);
    }

    public void setDarkMode(boolean enabled) {
        preferences.edit().putBoolean(DARK_MODE, enabled).apply();
        applyDarkMode();
    }

    public void applyDarkMode() {
        AppCompatDelegate.setDefaultNightMode(
                isDarkMode() ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
    }
}
