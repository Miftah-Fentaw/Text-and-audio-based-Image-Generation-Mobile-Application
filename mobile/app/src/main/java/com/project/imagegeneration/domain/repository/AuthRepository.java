package com.project.imagegeneration.domain.repository;

import androidx.annotation.Nullable;

import com.project.imagegeneration.domain.model.User;

/** Callbacks are delivered on the main thread. */
public interface AuthRepository {

    interface Callback {
        /** @param user the signed in user, or null after actions that do not return one */
        void onSuccess(@Nullable User user);

        void onError(String errorMessage);
    }

    @Nullable
    User getCurrentUser();

    /** Whether accounts live on the server, so they work on every phone. */
    boolean isOnServer();

    void signUp(String name, String email, String password, Callback callback);

    void signIn(String email, String password, Callback callback);

    /**
     * On the phone this sets the new password at once. On the server it asks for an email with a
     * link instead, and newPassword is not used.
     */
    void resetPassword(String email, @Nullable String newPassword, Callback callback);

    /** Pass empty passwords to keep the current one. */
    void updateProfile(String name, String currentPassword, String newPassword, Callback callback);

    /** Updates the signed in user from wherever accounts are kept. */
    void refresh(Callback callback);

    /** Deletes the account for good, after checking the password. Signs out. */
    void deleteAccount(String password, Callback callback);

    void signOut();
}
