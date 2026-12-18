package com.project.imagegeneration.data.local;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.project.imagegeneration.domain.model.User;

/**
 * The session: the access token sent to the server, the refresh token that gets a new one, when
 * the access token runs out, and the user. A Supabase session, or in debug builds a test session
 * from the server itself. Kept out of backups.
 */
public class TokenStore {

    /** Get a new access token when the current one has less than this left. */
    private static final long REFRESH_MARGIN_MS = 60_000;
    private static final String ACCESS = "token";
    private static final String REFRESH = "refresh_token";
    private static final String EXPIRES_AT = "expires_at";
    private static final String USER = "user";
    private static final String TEST = "test_session";

    private final SharedPreferences preferences;
    private final Gson gson = new Gson();

    public TokenStore(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences("session", Context.MODE_PRIVATE);
    }

    @Nullable
    public synchronized String getToken() {
        return preferences.getString(ACCESS, null);
    }

    @Nullable
    public synchronized String getRefreshToken() {
        return preferences.getString(REFRESH, null);
    }

    /** Milliseconds since 1970, or 0 when unknown. */
    public synchronized long getExpiresAt() {
        return preferences.getLong(EXPIRES_AT, 0);
    }

    /** Whether the access token has run out or is about to. */
    public synchronized boolean expiresSoon() {
        long expiresAt = getExpiresAt();
        return expiresAt > 0 && System.currentTimeMillis() > expiresAt - REFRESH_MARGIN_MS;
    }

    /** A test user's session, renewed with the phone's test key instead of a refresh token. */
    public synchronized boolean isTestSession() {
        return getToken() != null && preferences.getBoolean(TEST, false);
    }

    @Nullable
    public synchronized User getUser() {
        String json = preferences.getString(USER, null);
        return json != null && getToken() != null ? gson.fromJson(json, User.class) : null;
    }

    /** Written at once, not in the background: the very next request, maybe on another thread, needs it. */
    @SuppressLint("ApplySharedPref")
    public synchronized void save(String accessToken, @Nullable String refreshToken, long expiresAtMillis,
                                  @Nullable User user) {
        SharedPreferences.Editor editor = preferences.edit()
                .putString(ACCESS, accessToken)
                .putLong(EXPIRES_AT, expiresAtMillis)
                .remove(TEST);
        if (refreshToken != null) {
            editor.putString(REFRESH, refreshToken);
        }
        if (user != null) {
            editor.putString(USER, gson.toJson(user));
        }
        editor.commit();
    }

    /** Like {@link #save}, for a test session. Written at once for the same reason. */
    @SuppressLint("ApplySharedPref")
    public synchronized void saveTestSession(String accessToken, long expiresAtMillis, @Nullable User user) {
        SharedPreferences.Editor editor = preferences.edit()
                .putString(ACCESS, accessToken)
                .putLong(EXPIRES_AT, expiresAtMillis)
                .remove(REFRESH)
                .putBoolean(TEST, true);
        if (user != null) {
            editor.putString(USER, gson.toJson(user));
        }
        editor.commit();
    }

    public synchronized void saveUser(User user) {
        preferences.edit().putString(USER, gson.toJson(user)).apply();
    }

    @SuppressLint("ApplySharedPref")
    public synchronized void clear() {
        preferences.edit().clear().commit();
    }
}
