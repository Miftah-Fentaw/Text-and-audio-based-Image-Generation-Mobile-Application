package com.project.imagegeneration.domain.repository;

import androidx.annotation.Nullable;

import com.project.imagegeneration.domain.model.GoogleAccount;
import com.project.imagegeneration.domain.model.User;

/** The signed in user. Accounts are Supabase Auth accounts; the only way in is Sign in with Google. */
public interface AuthRepository {

    interface Callback {
        /** @param user the signed in user, or null after actions that do not return one */
        void onSuccess(@Nullable User user);

        void onError(String errorMessage);
    }

    @Nullable
    User getCurrentUser();

    /** Whether this build knows the Supabase project to sign in with. */
    boolean isSetUp();

    /** Signs in to Supabase with the account the user picked in Google's sheet. */
    void signInWithGoogle(GoogleAccount account, Callback callback);

    /** Debug builds only: signs in as this phone's test user, through the server alone. No Supabase needed. */
    void signInAsTestUser(Callback callback);

    /** Changes the name shown in the app and in Explore. */
    void updateName(String name, Callback callback);

    /** Whether new images are shared in Explore unless the user says otherwise. */
    void setDefaultPublic(boolean shared, Callback callback);

    /** Updates the signed in user from the server. */
    void refresh(Callback callback);

    /** Deletes the account and everything in it, for good. Signs out. */
    void deleteAccount(Callback callback);

    void signOut();
}
