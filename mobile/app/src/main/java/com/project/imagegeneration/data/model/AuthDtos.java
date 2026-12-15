package com.project.imagegeneration.data.model;

import com.google.gson.annotations.SerializedName;

/** Bodies and answers of the account endpoints under /api/auth. */
public final class AuthDtos {

    private AuthDtos() {
    }

    public static class Register {
        @SerializedName("name")
        final String name;
        @SerializedName("email")
        final String email;
        @SerializedName("password")
        final String password;

        public Register(String name, String email, String password) {
            this.name = name;
            this.email = email;
            this.password = password;
        }
    }

    public static class Login {
        @SerializedName("email")
        final String email;
        @SerializedName("password")
        final String password;

        public Login(String email, String password) {
            this.email = email;
            this.password = password;
        }
    }

    /** Answer of register and login. */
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
    }

    public static class ProfileUpdate {
        @SerializedName("name")
        final String name;

        public ProfileUpdate(String name) {
            this.name = name;
        }
    }

    public static class PasswordChange {
        @SerializedName("current_password")
        final String currentPassword;
        @SerializedName("new_password")
        final String newPassword;

        public PasswordChange(String currentPassword, String newPassword) {
            this.currentPassword = currentPassword;
            this.newPassword = newPassword;
        }
    }

    public static class PasswordReset {
        @SerializedName("email")
        final String email;

        public PasswordReset(String email) {
            this.email = email;
        }
    }

    public static class AccountDeletion {
        @SerializedName("password")
        final String password;

        public AccountDeletion(String password) {
            this.password = password;
        }
    }
}
