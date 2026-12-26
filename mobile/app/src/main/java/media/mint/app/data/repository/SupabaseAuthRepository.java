package media.mint.app.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import media.mint.app.R;
import media.mint.app.data.api.ApiClient;
import media.mint.app.data.api.ApiErrors;
import media.mint.app.data.api.Mappers;
import media.mint.app.data.api.SessionEvents;
import media.mint.app.data.auth.SupabaseClient;
import media.mint.app.data.local.TokenStore;
import media.mint.app.data.model.ApiDtos;
import media.mint.app.data.model.SupabaseDtos;
import media.mint.app.domain.model.GoogleAccount;
import media.mint.app.domain.model.User;
import media.mint.app.domain.repository.AuthRepository;

import retrofit2.Call;
import retrofit2.Response;

/**
 * Accounts are Supabase Auth users. Signing in gets a Supabase session; the server checks its
 * access token on every request and keeps the profile (name, sharing default) in its database.
 */
public class SupabaseAuthRepository implements AuthRepository {

    private final TokenStore tokens;

    public SupabaseAuthRepository(TokenStore tokens) {
        this.tokens = tokens;
    }

    @Nullable
    @Override
    public User getCurrentUser() {
        return tokens.getUser();
    }

    @Override
    public boolean isSetUp() {
        return SupabaseClient.isSetUp();
    }

    @Override
    public void signInWithGoogle(GoogleAccount account, Callback callback) {
        if (!isSetUp()) {
            callback.onError(ApiErrors.text(R.string.supabase_not_set_up));
            return;
        }
        SupabaseClient.service()
                .signInWithIdToken(new SupabaseDtos.IdTokenGrant(account.idToken, account.nonce))
                .enqueue(new SessionAnswer(callback, account));
    }

    @Override
    public void updateName(String name, Callback callback) {
        ApiClient.service().updateMe(new ApiDtos.MeUpdate(name.trim(), null)).enqueue(new MeAnswer(callback));
    }

    @Override
    public void setDefaultPublic(boolean shared, Callback callback) {
        ApiClient.service().updateMe(new ApiDtos.MeUpdate(null, shared)).enqueue(new MeAnswer(callback));
    }

    @Override
    public void refresh(Callback callback) {
        if (tokens.getToken() == null) {
            callback.onSuccess(null);
            return;
        }
        ApiClient.service().getMe().enqueue(new MeAnswer(callback));
    }

    @Override
    public void deleteAccount(Callback callback) {
        ApiClient.service().deleteMe().enqueue(new retrofit2.Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (!response.isSuccessful()) {
                    callback.onError(ApiErrors.describe(response));
                    return;
                }
                tokens.clear();
                callback.onSuccess(null);
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                callback.onError(ApiErrors.describe(t));
            }
        });
    }

    @Override
    public void signOut() {
        String token = tokens.getToken();
        tokens.clear();
        if (token != null && isSetUp()) {
            // Ends the session at Supabase too. Nothing to do if it fails: the phone has forgotten it.
            SupabaseClient.service().logout("Bearer " + token).enqueue(new retrofit2.Callback<Void>() {
                @Override
                public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                }

                @Override
                public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                }
            });
        }
    }

    /** The user as Supabase describes them, until the server has answered. */
    private static User fromSupabase(SupabaseDtos.SupabaseUser user, @Nullable GoogleAccount google) {
        SupabaseDtos.Metadata meta = user.userMetadata != null ? user.userMetadata : new SupabaseDtos.Metadata();
        String name = meta.fullName != null ? meta.fullName : meta.name;
        if (name == null && google != null) {
            name = google.name;
        }
        String email = user.email != null ? user.email : (google != null ? google.email : "");
        if (name == null || name.trim().isEmpty()) {
            name = email.contains("@") ? email.substring(0, email.indexOf('@')) : ApiErrors.text(R.string.guest);
        }
        String photo = meta.avatarUrl != null ? meta.avatarUrl : meta.picture;
        if (photo == null && google != null) {
            photo = google.photoUrl;
        }
        return new User(user.id, name, email, photo, false);
    }

    /** Keeps a new Supabase session, then asks the server for the profile it keeps. */
    private class SessionAnswer implements retrofit2.Callback<SupabaseDtos.Session> {

        private final Callback callback;
        @Nullable
        private final GoogleAccount google;

        SessionAnswer(Callback callback, @Nullable GoogleAccount google) {
            this.callback = callback;
            this.google = google;
        }

        @Override
        public void onResponse(@NonNull Call<SupabaseDtos.Session> call,
                               @NonNull Response<SupabaseDtos.Session> response) {
            SupabaseDtos.Session session = response.body();
            if (!response.isSuccessful() || session == null || session.accessToken == null || session.user == null) {
                String reason = SupabaseClient.errorOf(response);
                callback.onError(reason != null
                        ? ApiErrors.format(R.string.supabase_refused, reason)
                        : ApiErrors.describe(response));
                return;
            }
            User user = fromSupabase(session.user, google);
            tokens.save(session.accessToken, session.refreshToken, SupabaseClient.expiryOf(session), user);
            ApiClient.service().getMe().enqueue(new retrofit2.Callback<ApiDtos.Me>() {
                @Override
                public void onResponse(@NonNull Call<ApiDtos.Me> call, @NonNull Response<ApiDtos.Me> me) {
                    if (me.code() == 401) {
                        // The server can't check Supabase's tokens: its settings don't match this app's
                        tokens.clear();
                        SessionEvents.handled();
                        callback.onError(ApiErrors.format(R.string.error_server_sign_in, ApiErrors.describe(me)));
                        return;
                    }
                    finish(me.isSuccessful() && me.body() != null && me.body().id != null
                            ? Mappers.toUser(me.body()) : user);
                }

                @Override
                public void onFailure(@NonNull Call<ApiDtos.Me> call, @NonNull Throwable t) {
                    if (tokens.getToken() == null) {
                        SessionEvents.handled();
                        callback.onError(ApiErrors.describe(t));
                        return;
                    }
                    // The server can't be reached: sign in anyway, the screens say what's wrong
                    finish(user);
                }
            });
        }

        private void finish(User user) {
            tokens.saveUser(user);
            SessionEvents.handled();
            callback.onSuccess(user);
        }

        @Override
        public void onFailure(@NonNull Call<SupabaseDtos.Session> call, @NonNull Throwable t) {
            callback.onError(ApiErrors.describe(t));
        }
    }

    /** Keeps the profile the server answered with. */
    private class MeAnswer implements retrofit2.Callback<ApiDtos.Me> {

        private final Callback callback;

        MeAnswer(Callback callback) {
            this.callback = callback;
        }

        @Override
        public void onResponse(@NonNull Call<ApiDtos.Me> call, @NonNull Response<ApiDtos.Me> response) {
            if (!response.isSuccessful() || response.body() == null || response.body().id == null) {
                callback.onError(ApiErrors.describe(response));
                return;
            }
            User user = Mappers.toUser(response.body());
            if (tokens.getToken() != null) {
                tokens.saveUser(user);
            }
            callback.onSuccess(user);
        }

        @Override
        public void onFailure(@NonNull Call<ApiDtos.Me> call, @NonNull Throwable t) {
            callback.onError(ApiErrors.describe(t));
        }
    }
}
