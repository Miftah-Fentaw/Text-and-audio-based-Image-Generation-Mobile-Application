package com.project.imagegeneration.domain.repository;

import androidx.annotation.Nullable;

import com.project.imagegeneration.domain.model.User;

/** Callbacks are delivered on the main thread. */
public interface AuthRepository {

    interface Callback {
        void onSuccess(User user);
        void onError(String errorMessage);
    }

    @Nullable
    User getCurrentUser();

    void signUp(String name, String email, String password, Callback callback);

    void signIn(String email, String password, Callback callback);

    void resetPassword(String email, String newPassword, Callback callback);

    /** Pass empty passwords to keep the current one. */
    void updateProfile(String name, String currentPassword, String newPassword, Callback callback);

    void signOut();
}
