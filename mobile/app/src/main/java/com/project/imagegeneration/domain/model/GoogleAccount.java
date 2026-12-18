package com.project.imagegeneration.domain.model;

import androidx.annotation.Nullable;

/** What Google hands the app after the user picks an account. */
public class GoogleAccount {

    /** Proves the sign in to Supabase */
    public final String idToken;
    /** The nonce whose SHA-256 hash went to Google. Supabase checks the two match. */
    public final String nonce;
    public final String email;
    public final String name;
    @Nullable
    public final String photoUrl;

    public GoogleAccount(String idToken, String nonce, String email, String name, @Nullable String photoUrl) {
        this.idToken = idToken;
        this.nonce = nonce;
        this.email = email;
        this.name = name;
        this.photoUrl = photoUrl;
    }
}
