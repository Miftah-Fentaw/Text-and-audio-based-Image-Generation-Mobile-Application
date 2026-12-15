package com.project.imagegeneration.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.project.imagegeneration.R;
import com.project.imagegeneration.domain.model.GoogleAccount;
import com.project.imagegeneration.domain.model.User;
import com.project.imagegeneration.domain.repository.AuthRepository;

import java.util.Locale;
import java.util.UUID;

/**
 * Accounts kept on the phone, one per Google account that signed in here. Used until the backend
 * has accounts (BuildConfig.SERVER_ACCOUNTS). Each keeps its own gallery and saved ideas.
 */
public class LocalAuthRepository implements AuthRepository {

    private static final String SESSION = "session";
    private static final String ACCOUNT_PREFIX = "account:";

    private static class Account {
        String id;
        String name;
        String email;
        String photoUrl;

        User toUser() {
            return new User(id, name, email, photoUrl);
        }
    }

    private final Context context;
    private final SharedPreferences preferences;
    private final Gson gson = new Gson();

    public LocalAuthRepository(Context context) {
        this.context = context.getApplicationContext();
        this.preferences = this.context.getSharedPreferences("accounts", Context.MODE_PRIVATE);
    }

    @Nullable
    @Override
    public User getCurrentUser() {
        Account account = current();
        return account != null ? account.toUser() : null;
    }

    @Override
    public boolean isOnServer() {
        return false;
    }

    @Override
    public void signInWithGoogle(GoogleAccount google, Callback callback) {
        Account account = find(google.email);
        if (account == null) {
            account = new Account();
            account.id = UUID.randomUUID().toString();
            account.email = normalize(google.email);
            account.name = google.name;
        }
        // A name changed in the app is kept; the picture follows Google
        if (account.name == null || account.name.trim().isEmpty()) {
            account.name = google.name;
        }
        account.photoUrl = google.photoUrl;
        save(account);
        preferences.edit().putString(SESSION, account.email).apply();
        callback.onSuccess(account.toUser());
    }

    @Override
    public void updateName(String name, Callback callback) {
        Account account = current();
        if (account == null) {
            callback.onError(context.getString(R.string.error_generic));
            return;
        }
        account.name = name.trim();
        save(account);
        callback.onSuccess(account.toUser());
    }

    @Override
    public void refresh(Callback callback) {
        callback.onSuccess(getCurrentUser());
    }

    @Override
    public void deleteAccount(Callback callback) {
        Account account = current();
        if (account == null) {
            callback.onError(context.getString(R.string.error_generic));
            return;
        }
        preferences.edit().remove(ACCOUNT_PREFIX + account.email).remove(SESSION).apply();
        callback.onSuccess(null);
    }

    @Override
    public void signOut() {
        preferences.edit().remove(SESSION).apply();
    }

    @Nullable
    private Account current() {
        String email = preferences.getString(SESSION, null);
        return email != null ? find(email) : null;
    }

    @Nullable
    private Account find(String email) {
        String json = preferences.getString(ACCOUNT_PREFIX + normalize(email), null);
        return json != null ? gson.fromJson(json, Account.class) : null;
    }

    private void save(Account account) {
        preferences.edit().putString(ACCOUNT_PREFIX + account.email, gson.toJson(account)).apply();
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
