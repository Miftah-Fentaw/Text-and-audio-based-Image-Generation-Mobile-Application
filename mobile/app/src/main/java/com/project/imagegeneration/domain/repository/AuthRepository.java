package com.project.imagegeneration.domain.repository;

import androidx.annotation.Nullable;

import com.project.imagegeneration.domain.model.GoogleAccount;
import com.project.imagegeneration.domain.model.User;

/** The signed in user. The only way in is Sign in with Google. */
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

    /** Signs in with the account the user picked in Google's sheet. */
    void signInWithGoogle(GoogleAccount account, Callback callback);

    /** Changes the name shown in the app. */
    void updateName(String name, Callback callback);

    /** Updates the signed in user from wherever accounts are kept. */
    void refresh(Callback callback);

    /** Deletes the account for good. Signs out. */
    void deleteAccount(Callback callback);

    void signOut();
}
