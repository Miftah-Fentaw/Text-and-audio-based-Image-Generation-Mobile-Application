package com.project.imagegeneration.data.local;

import android.app.UiModeManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Base64;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;

import com.project.imagegeneration.BuildConfig;
import com.project.imagegeneration.domain.model.AspectRatio;
import com.project.imagegeneration.domain.model.ImageStyle;

import java.security.SecureRandom;

/** Settings of the app, the same for every account on the phone. */
public class AppPreferences {

    public static final String THEME_DARK = "dark";
    public static final String THEME_LIGHT = "light";
    public static final String THEME_SYSTEM = "system";

    /** Speech is turned into text on the phone, and the text can be edited before it is sent. */
    public static final String VOICE_ON_PHONE = "phone";
    /** The recording is sent, and the server turns it into words. */
    public static final String VOICE_ON_SERVER = "server";

    private static final String ONBOARDING_COMPLETE = "onboarding_complete";
    private static final String THEME = "theme";
    private static final String SERVER_URL = "server_url";
    private static final String DEFAULT_STYLE = "default_style";
    private static final String DEFAULT_RATIO = "default_ratio";
    private static final String VOICE_LANGUAGE = "voice_language";
    private static final String VOICE_MODE = "voice_mode";
    private static final String AUTO_SAVE = "auto_save";
    private static final String NOTIFY = "notify";
    private static final String ASKED_NOTIFICATIONS = "asked_notifications";
    private static final String MODEL = "model";
    private static final String MODELS_CACHE = "models_cache";
    private static final String TEST_USER_KEY = "test_user_key";
    private static final String ACTIVITY_SEEN = "activity_seen_";

    private final SharedPreferences preferences;

    private final Context context;

    public AppPreferences(Context context) {
        this.context = context.getApplicationContext();
        preferences = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
    }

    public boolean isOnboardingComplete() {
        return preferences.getBoolean(ONBOARDING_COMPLETE, false);
    }

    public void setOnboardingComplete() {
        preferences.edit().putBoolean(ONBOARDING_COMPLETE, true).apply();
    }

    // Look

    public String getTheme() {
        return preferences.getString(THEME, THEME_SYSTEM);
    }

    public void setTheme(String theme) {
        preferences.edit().putString(THEME, theme).apply();
        applyTheme();
    }

    public void applyTheme() {
        String theme = getTheme();
        AppCompatDelegate.setDefaultNightMode(THEME_LIGHT.equals(theme) ? AppCompatDelegate.MODE_NIGHT_NO
                : THEME_SYSTEM.equals(theme) ? AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                : AppCompatDelegate.MODE_NIGHT_YES);
        // Android 12 and newer draw the splash before the app runs; this tells them which colours to use
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            UiModeManager uiMode = context.getSystemService(UiModeManager.class);
            if (uiMode != null) {
                uiMode.setApplicationNightMode(THEME_LIGHT.equals(theme) ? UiModeManager.MODE_NIGHT_NO
                        : THEME_SYSTEM.equals(theme) ? UiModeManager.MODE_NIGHT_AUTO
                        : UiModeManager.MODE_NIGHT_YES);
            }
        }
    }

    // Server

    /** The address of the backend, ending with "/". */
    public String getServerUrl() {
        String url = preferences.getString(SERVER_URL, null);
        return url != null ? url : BuildConfig.BASE_URL;
    }

    /** @param url null goes back to the address the app was built with */
    public void setServerUrl(String url) {
        if (url == null || url.equals(BuildConfig.BASE_URL)) {
            preferences.edit().remove(SERVER_URL).apply();
        } else {
            preferences.edit().putString(SERVER_URL, url).apply();
        }
    }

    // Activity

    /** When this account last looked at its activity, in milliseconds since 1970, or 0 if never. */
    public long getActivitySeenAt(String userId) {
        return preferences.getLong(ACTIVITY_SEEN + userId, 0);
    }

    public void setActivitySeenAt(String userId, long time) {
        preferences.edit().putLong(ACTIVITY_SEEN + userId, time).apply();
    }

    /**
     * Debug builds: the random key that signs in as this phone's test user. Made the first time;
     * signing out keeps it, so signing in again finds the same images.
     */
    public synchronized String getTestUserKey() {
        String key = preferences.getString(TEST_USER_KEY, null);
        if (key == null) {
            byte[] bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
            key = Base64.encodeToString(bytes, Base64.URL_SAFE | Base64.NO_PADDING | Base64.NO_WRAP);
            preferences.edit().putString(TEST_USER_KEY, key).apply();
        }
        return key;
    }

    // Creating

    public ImageStyle getDefaultStyle() {
        return ImageStyle.from(preferences.getString(DEFAULT_STYLE, null));
    }

    public void setDefaultStyle(ImageStyle style) {
        preferences.edit().putString(DEFAULT_STYLE, style.id).apply();
    }

    public AspectRatio getDefaultRatio() {
        return AspectRatio.from(preferences.getString(DEFAULT_RATIO, null));
    }

    public void setDefaultRatio(AspectRatio ratio) {
        preferences.edit().putString(DEFAULT_RATIO, ratio.value).apply();
    }

    /** The id of the image model the user picked, or null for the server's default. */
    @Nullable
    public String getModelId() {
        return preferences.getString(MODEL, null);
    }

    public void setModelId(@Nullable String id) {
        preferences.edit().putString(MODEL, id).apply();
    }

    /** The server's last list of models, as it sent it, so Create can show it at once. */
    @Nullable
    public String getModelsCache() {
        return preferences.getString(MODELS_CACHE, null);
    }

    public void setModelsCache(String json) {
        preferences.edit().putString(MODELS_CACHE, json).apply();
    }

    /** A language tag such as "en-US", or empty for the language of the phone. */
    public String getVoiceLanguage() {
        return preferences.getString(VOICE_LANGUAGE, "");
    }

    public void setVoiceLanguage(String tag) {
        preferences.edit().putString(VOICE_LANGUAGE, tag).apply();
    }

    public String getVoiceMode() {
        return preferences.getString(VOICE_MODE, VOICE_ON_PHONE);
    }

    public void setVoiceMode(String mode) {
        preferences.edit().putString(VOICE_MODE, mode).apply();
    }

    /** New images are copied to the phone's photos as soon as they are ready. */
    public boolean isAutoSave() {
        return preferences.getBoolean(AUTO_SAVE, false);
    }

    public void setAutoSave(boolean enabled) {
        preferences.edit().putBoolean(AUTO_SAVE, enabled).apply();
    }

    /** A notification says when an image is ready while the app is in the background. */
    public boolean isNotifyEnabled() {
        return preferences.getBoolean(NOTIFY, true);
    }

    public void setNotifyEnabled(boolean enabled) {
        preferences.edit().putBoolean(NOTIFY, enabled).apply();
    }

    /** Whether the app has asked for permission to notify, so it asks only once by itself. */
    public boolean hasAskedForNotifications() {
        return preferences.getBoolean(ASKED_NOTIFICATIONS, false);
    }

    public void setAskedForNotifications() {
        preferences.edit().putBoolean(ASKED_NOTIFICATIONS, true).apply();
    }
}
