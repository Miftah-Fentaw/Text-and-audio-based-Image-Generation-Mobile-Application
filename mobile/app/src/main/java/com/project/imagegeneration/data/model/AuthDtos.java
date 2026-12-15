package com.project.imagegeneration.data.model;

import com.google.gson.annotations.SerializedName;

/** Bodies and answers of the account endpoints under /api/auth. */
public final class AuthDtos {

    private AuthDtos() {
    }

    /** The ID token from Sign in with Google, for the server to check with Google. */
    public static class GoogleSignIn {
        @SerializedName("id_token")
        final String idToken;

        public GoogleSignIn(String idToken) {
            this.idToken = idToken;
        }
    }

    /** Answer of signing in. */
    public static class Session {
        @SerializedName("access_token")
        public String accessToken;
        @SerializedName("token_type")
        public String tokenType;
        @SerializedName("user")
        public UserDto user;
    }

    public static class UserDto {
        @SerializedName("id")
        public String id;
        @SerializedName("name")
        public String name;
        @SerializedName("email")
        public String email;
        @SerializedName("picture")
        public String picture;
    }

    public static class ProfileUpdate {
        @SerializedName("name")
        final String name;

        public ProfileUpdate(String name) {
            this.name = name;
        }
    }
}
