package com.project.imagegeneration.data.local;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.google.gson.Gson;
import com.project.imagegeneration.R;
import com.project.imagegeneration.domain.model.User;
import com.project.imagegeneration.domain.repository.AuthRepository;

import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Accounts that exist only on this phone, used while BuildConfig.SERVER_ACCOUNTS is false.
 *
 * Switch to {@link com.project.imagegeneration.data.repository.RemoteAuthRepository} once the backend
 * has accounts: {@link #resetPassword} here cannot prove that the person owns the email address.
 */
public class LocalAuthRepository implements AuthRepository {

    private static final String SESSION = "session";
    private static final String ACCOUNT_PREFIX = "account:";

    private static class Account {
        String id;
        String name;
        String email;
        String passwordHash;

        User toUser() {
            return new User(id, name, email);
        }
    }

    /** Runs off the main thread because password hashing is slow on purpose. Returns null when signed out. */
    private interface Work {
        @Nullable
        Account run() throws AuthException;
    }

    private static class AuthException extends Exception {
        @StringRes
        final int message;

        AuthException(@StringRes int message) {
            this.message = message;
        }
    }

    private final Context context;
    private final SharedPreferences preferences;
    private final Gson gson = new Gson();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainThread = new Handler(Looper.getMainLooper());

    public LocalAuthRepository(Context context) {
        this.context = context.getApplicationContext();
        this.preferences = this.context.getSharedPreferences("accounts", Context.MODE_PRIVATE);
    }

    @Nullable
    @Override
    public User getCurrentUser() {
        String email = preferences.getString(SESSION, null);
        Account account = email != null ? find(email) : null;
        return account != null ? account.toUser() : null;
    }

    @Override
    public boolean isOnServer() {
        return false;
    }

    @Override
    public void signUp(String name, String email, String password, Callback callback) {
        execute(callback, () -> {
            if (find(email) != null) {
                throw new AuthException(R.string.error_email_taken);
            }
            Account account = new Account();
            account.id = UUID.randomUUID().toString();
            account.name = name;
            account.email = normalize(email);
            account.passwordHash = PasswordHasher.hash(password);
            save(account);
            startSession(account);
            return account;
        });
    }

    @Override
    public void signIn(String email, String password, Callback callback) {
        execute(callback, () -> {
            Account account = find(email);
            if (account == null || !PasswordHasher.verify(password, account.passwordHash)) {
                throw new AuthException(R.string.error_wrong_login);
            }
            startSession(account);
            return account;
        });
    }

    @Override
    public void resetPassword(String email, @Nullable String newPassword, Callback callback) {
        execute(callback, () -> {
            Account account = find(email);
            if (account == null) {
                throw new AuthException(R.string.error_no_account);
            }
            account.passwordHash = PasswordHasher.hash(newPassword != null ? newPassword : "");
            save(account);
            return account;
        });
    }

    @Override
    public void updateProfile(String name, String currentPassword, String newPassword, Callback callback) {
        execute(callback, () -> {
            String email = preferences.getString(SESSION, null);
            Account account = email != null ? find(email) : null;
            if (account == null) {
                throw new AuthException(R.string.error_generic);
            }
            if (!newPassword.isEmpty()) {
                if (!PasswordHasher.verify(currentPassword, account.passwordHash)) {
                    throw new AuthException(R.string.error_wrong_password);
                }
                account.passwordHash = PasswordHasher.hash(newPassword);
            }
            account.name = name;
            save(account);
            return account;
        });
    }

    @Override
    public void refresh(Callback callback) {
        callback.onSuccess(getCurrentUser());
    }

    @Override
    public void deleteAccount(String password, Callback callback) {
        execute(callback, () -> {
            String email = preferences.getString(SESSION, null);
            Account account = email != null ? find(email) : null;
            if (account == null) {
                throw new AuthException(R.string.error_generic);
            }
            if (!PasswordHasher.verify(password, account.passwordHash)) {
                throw new AuthException(R.string.error_wrong_password);
            }
            preferences.edit().remove(ACCOUNT_PREFIX + account.email).remove(SESSION).apply();
            return null;
        });
    }

    @Override
    public void signOut() {
        preferences.edit().remove(SESSION).apply();
    }

    private void execute(Callback callback, Work work) {
        executor.execute(() -> {
            try {
                Account account = work.run();
                User user = account != null ? account.toUser() : null;
                mainThread.post(() -> callback.onSuccess(user));
            } catch (AuthException e) {
                mainThread.post(() -> callback.onError(context.getString(e.message)));
            }
        });
    }

    @Nullable
    private Account find(String email) {
        String json = preferences.getString(ACCOUNT_PREFIX + normalize(email), null);
        return json != null ? gson.fromJson(json, Account.class) : null;
    }

    private void save(Account account) {
        preferences.edit().putString(ACCOUNT_PREFIX + account.email, gson.toJson(account)).apply();
    }

    private void startSession(Account account) {
        preferences.edit().putString(SESSION, account.email).apply();
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
