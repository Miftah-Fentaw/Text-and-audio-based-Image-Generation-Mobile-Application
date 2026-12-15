package com.project.imagegeneration.domain.model;

import androidx.annotation.Nullable;

/** What Google hands the app after the user picks an account. */
public class GoogleAccount {

    /** Proves the sign in to the server. Null only for the test user of debug builds. */
    @Nullable
    public final String idToken;
    public final String email;
    public final String name;
    @Nullable
    public final String photoUrl;

    public GoogleAccount(@Nullable String idToken, String email, String name, @Nullable String photoUrl) {
        this.idToken = idToken;
        this.email = email;
        this.name = name;
        this.photoUrl = photoUrl;
    }

    /** Lets debug builds be tried before Sign in with Google is set up. Never offered in release builds. */
    public static GoogleAccount testUser() {
        return new GoogleAccount(null, "test.user@example.test", "Test User", null);
    }

    public boolean isTestUser() {
        return idToken == null;
    }
}
