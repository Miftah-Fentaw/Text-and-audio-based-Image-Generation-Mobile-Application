package com.project.imagegeneration.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.project.imagegeneration.domain.model.User;

/** The session with the server: its token and the user it belongs to. Kept out of backups. */
public class TokenStore {

    private static final String TOKEN = "token";
    private static final String USER = "user";

    private final SharedPreferences preferences;
    private final Gson gson = new Gson();

    public TokenStore(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences("session", Context.MODE_PRIVATE);
    }

    @Nullable
    public synchronized String getToken() {
        return preferences.getString(TOKEN, null);
    }

    @Nullable
    public synchronized User getUser() {
        String json = preferences.getString(USER, null);
        return json != null && getToken() != null ? gson.fromJson(json, User.class) : null;
    }

    public synchronized void save(String token, User user) {
        preferences.edit().putString(TOKEN, token).putString(USER, gson.toJson(user)).apply();
    }

    public synchronized void saveUser(User user) {
        preferences.edit().putString(USER, gson.toJson(user)).apply();
    }

    public synchronized void clear() {
        preferences.edit().clear().apply();
    }
}
