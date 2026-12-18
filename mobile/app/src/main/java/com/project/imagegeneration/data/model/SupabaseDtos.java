package com.project.imagegeneration.data.model;

import com.google.gson.annotations.SerializedName;

/** Bodies and answers of Supabase Auth (GoTrue). Read by Gson. */
public final class SupabaseDtos {

    private SupabaseDtos() {
    }

    /** POST /auth/v1/token?grant_type=id_token */
    public static class IdTokenGrant {
        @SerializedName("provider")
        final String provider = "google";
        @SerializedName("id_token")
        final String idToken;
        /** The nonce before hashing; Supabase hashes it and compares it with the one in the token */
        @SerializedName("nonce")
        final String nonce;

        public IdTokenGrant(String idToken, String nonce) {
            this.idToken = idToken;
            this.nonce = nonce;
        }
    }

    /** POST /auth/v1/token?grant_type=refresh_token */
    public static class RefreshGrant {
        @SerializedName("refresh_token")
        final String refreshToken;

        public RefreshGrant(String refreshToken) {
            this.refreshToken = refreshToken;
        }
    }

    public static class Session {
        @SerializedName("access_token")
        public String accessToken;
        @SerializedName("refresh_token")
        public String refreshToken;
        /** Seconds from now */
        @SerializedName("expires_in")
        public long expiresIn;
        /** Seconds since 1970 */
        @SerializedName("expires_at")
        public long expiresAt;
        @SerializedName("user")
        public SupabaseUser user;
    }

    public static class SupabaseUser {
        @SerializedName("id")
        public String id;
        @SerializedName("email")
        public String email;
        @SerializedName("is_anonymous")
        public boolean isAnonymous;
        @SerializedName("user_metadata")
        public Metadata userMetadata;
    }

    public static class Metadata {
        @SerializedName("full_name")
        public String fullName;
        @SerializedName("name")
        public String name;
        @SerializedName("avatar_url")
        public String avatarUrl;
        @SerializedName("picture")
        public String picture;
    }
}
