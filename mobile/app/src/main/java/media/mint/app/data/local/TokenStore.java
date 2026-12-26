package media.mint.app.data.local;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import com.google.gson.Gson;
import media.mint.app.domain.model.User;

/**
 * The session: the access token sent to the server, the refresh token that gets a new one, when
 * the access token runs out, and the user, all from Supabase. Kept out of backups.
 */
public class TokenStore {

    /** Get a new access token when the current one has less than this left. */
    private static final long REFRESH_MARGIN_MS = 60_000;
    private static final String ACCESS = "token";
    private static final String REFRESH = "refresh_token";
    private static final String EXPIRES_AT = "expires_at";
    private static final String USER = "user";

    private final SharedPreferences preferences;
    private final Gson gson = new Gson();

    public TokenStore(Context context) {
        this(context.getApplicationContext().getSharedPreferences("session", Context.MODE_PRIVATE));
    }

    /** For tests */
    public TokenStore(SharedPreferences preferences) {
        this.preferences = preferences;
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
        return expiresWithin(REFRESH_MARGIN_MS);
    }

    public synchronized boolean hasExpired() {
        return expiresWithin(0);
    }

    public synchronized boolean expiresWithin(long millis) {
        long expiresAt = getExpiresAt();
        return expiresAt > 0 && System.currentTimeMillis() > expiresAt - millis;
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
                .putLong(EXPIRES_AT, expiresAtMillis);
        if (refreshToken != null) {
            editor.putString(REFRESH, refreshToken);
        }
        if (user != null) {
            editor.putString(USER, gson.toJson(user));
        }
        editor.commit();
    }

    /**
     * Keeps a renewed session, unless the user signed out or in again while it was asked for.
     *
     * @param usedRefreshToken the refresh token the new session was made with
     */
    public synchronized boolean renew(String usedRefreshToken, String accessToken, @Nullable String refreshToken,
                                      long expiresAtMillis) {
        if (!usedRefreshToken.equals(getRefreshToken())) {
            return false;
        }
        save(accessToken, refreshToken, expiresAtMillis, null);
        return true;
    }

    /** Forgets the session if this is still its access token. */
    public synchronized boolean clearToken(String accessToken) {
        if (!accessToken.equals(getToken())) {
            return false;
        }
        clear();
        return true;
    }

    public synchronized void saveUser(User user) {
        preferences.edit().putString(USER, gson.toJson(user)).apply();
    }

    @SuppressLint("ApplySharedPref")
    public synchronized void clear() {
        preferences.edit().clear().commit();
    }
}
