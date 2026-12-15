package com.project.imagegeneration.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project.imagegeneration.R;
import com.project.imagegeneration.data.api.ApiClient;
import com.project.imagegeneration.data.api.ApiErrors;
import com.project.imagegeneration.data.local.TokenStore;
import com.project.imagegeneration.data.model.AuthDtos;
import com.project.imagegeneration.domain.model.User;
import com.project.imagegeneration.domain.repository.AuthRepository;

import retrofit2.Call;
import retrofit2.Response;

/**
 * Accounts on the server. The app uses this class when BuildConfig.SERVER_ACCOUNTS is true;
 * the endpoints are described in docs/api.md.
 */
public class RemoteAuthRepository implements AuthRepository {

    private final TokenStore tokens;

    public RemoteAuthRepository(TokenStore tokens) {
        this.tokens = tokens;
    }

    @Nullable
    @Override
    public User getCurrentUser() {
        return tokens.getUser();
    }

    @Override
    public boolean isOnServer() {
        return true;
    }

    @Override
    public void signUp(String name, String email, String password, Callback callback) {
        ApiClient.service().register(new AuthDtos.Register(name.trim(), email.trim(), password))
                .enqueue(new Answer<>(callback, this::startSession));
    }

    @Override
    public void signIn(String email, String password, Callback callback) {
        ApiClient.service().login(new AuthDtos.Login(email.trim(), password))
                .enqueue(new Answer<AuthDtos.Session>(callback, this::startSession) {
                    @Override
                    String describe(Response<AuthDtos.Session> response) {
                        // Never say which of the two was wrong
                        return response.code() == 401 || response.code() == 400
                                ? ApiErrors.text(R.string.error_wrong_login) : super.describe(response);
                    }
                });
    }

    @Override
    public void resetPassword(String email, @Nullable String newPassword, Callback callback) {
        ApiClient.service().forgotPassword(new AuthDtos.PasswordReset(email.trim()))
                .enqueue(new Answer<Void>(callback, ignored -> null, false));
    }

    @Override
    public void updateProfile(String name, String currentPassword, String newPassword, Callback callback) {
        ApiClient.service().updateMe(new AuthDtos.ProfileUpdate(name.trim()))
                .enqueue(new Answer<>(new Callback() {
                    @Override
                    public void onSuccess(@Nullable User user) {
                        if (newPassword.isEmpty()) {
                            callback.onSuccess(user);
                            return;
                        }
                        ApiClient.service().changePassword(new AuthDtos.PasswordChange(currentPassword, newPassword))
                                .enqueue(new Answer<Void>(callback, ignored -> user, false) {
                                    @Override
                                    String describe(Response<Void> response) {
                                        return response.code() == 400 || response.code() == 403
                                                ? ApiErrors.text(R.string.error_wrong_password) : super.describe(response);
                                    }
                                });
                    }

                    @Override
                    public void onError(String errorMessage) {
                        callback.onError(errorMessage);
                    }
                }, this::keepUser));
    }

    @Override
    public void refresh(Callback callback) {
        if (tokens.getToken() == null) {
            callback.onSuccess(null);
            return;
        }
        ApiClient.service().getMe().enqueue(new Answer<>(callback, this::keepUser));
    }

    @Override
    public void deleteAccount(String password, Callback callback) {
        ApiClient.service().deleteMe(new AuthDtos.AccountDeletion(password))
                .enqueue(new Answer<Void>(callback, ignored -> {
                    tokens.clear();
                    return null;
                }, false) {
                    @Override
                    String describe(Response<Void> response) {
                        return response.code() == 400 || response.code() == 403
                                ? ApiErrors.text(R.string.error_wrong_password) : super.describe(response);
                    }
                });
    }

    @Override
    public void signOut() {
        tokens.clear();
    }

    private User startSession(AuthDtos.Session session) {
        User user = toUser(session.user);
        tokens.save(session.accessToken, user);
        return user;
    }

    private User keepUser(AuthDtos.UserDto dto) {
        User user = toUser(dto);
        tokens.saveUser(user);
        return user;
    }

    private static User toUser(AuthDtos.UserDto dto) {
        if (dto == null || dto.id == null) {
            throw new IllegalStateException("The answer has no user");
        }
        return new User(dto.id, dto.name != null ? dto.name : "", dto.email != null ? dto.email : "");
    }

    /** Hands a server answer to the callback, turned into a user by the given step. */
    private interface Step<T> {
        @Nullable
        User apply(T body);
    }

    private static class Answer<T> implements retrofit2.Callback<T> {

        private final Callback callback;
        private final Step<T> step;
        private final boolean bodyRequired;

        /** For answers with a body. */
        Answer(Callback callback, Step<T> step) {
            this(callback, step, true);
        }

        Answer(Callback callback, Step<T> step, boolean bodyRequired) {
            this.callback = callback;
            this.step = step;
            this.bodyRequired = bodyRequired;
        }

        @Override
        public void onResponse(@NonNull Call<T> call, @NonNull Response<T> response) {
            if (!response.isSuccessful()) {
                callback.onError(describe(response));
                return;
            }
            T body = response.body();
            if (body == null && bodyRequired) {
                callback.onError(ApiErrors.text(R.string.error_bad_answer));
                return;
            }
            try {
                callback.onSuccess(step.apply(body));
            } catch (RuntimeException e) {
                // A body without the fields the app needs
                callback.onError(ApiErrors.text(R.string.error_bad_answer));
            }
        }

        String describe(Response<T> response) {
            return ApiErrors.describe(response);
        }

        @Override
        public void onFailure(@NonNull Call<T> call, @NonNull Throwable t) {
            callback.onError(ApiErrors.describe(t));
        }
    }
}
