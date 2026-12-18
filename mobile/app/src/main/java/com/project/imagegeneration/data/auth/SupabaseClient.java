package com.project.imagegeneration.data.auth;

import androidx.annotation.Nullable;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.project.imagegeneration.BuildConfig;
import com.project.imagegeneration.data.local.TokenStore;
import com.project.imagegeneration.data.model.SupabaseDtos;
import com.project.imagegeneration.util.Constants;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.ResponseBody;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Supabase Auth, for signing in and for new access tokens. The project's URL and anon key come
 * from local.properties (see docs/development.md). The anon key is public by design.
 */
public final class SupabaseClient {

    private static final Object REFRESH_LOCK = new Object();
    private static SupabaseService service;

    private SupabaseClient() {
    }

    public static boolean isSetUp() {
        return !BuildConfig.SUPABASE_URL.trim().isEmpty() && !BuildConfig.SUPABASE_ANON_KEY.trim().isEmpty();
    }

    public static synchronized SupabaseService service() {
        if (service == null) {
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(BuildConfig.DEBUG ? HttpLoggingInterceptor.Level.BASIC : HttpLoggingInterceptor.Level.NONE);
            logging.redactHeader("Authorization");
            logging.redactHeader("apikey");
            OkHttpClient client = new OkHttpClient.Builder()
                    .connectTimeout(Constants.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .readTimeout(Constants.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .addInterceptor(chain -> chain.proceed(chain.request().newBuilder()
                            .header("apikey", BuildConfig.SUPABASE_ANON_KEY.trim())
                            .build()))
                    .addInterceptor(logging)
                    .build();
            String url = BuildConfig.SUPABASE_URL.trim();
            service = new Retrofit.Builder()
                    .baseUrl(url.endsWith("/") ? url : url + "/")
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(SupabaseService.class);
        }
        return service;
    }

    /** When a session runs out, in milliseconds since 1970. */
    public static long expiryOf(SupabaseDtos.Session session) {
        if (session.expiresAt > 0) {
            return session.expiresAt * 1000L;
        }
        return System.currentTimeMillis() + Math.max(60, session.expiresIn) * 1000L;
    }

    /**
     * Gets a new access token with the refresh token. Blocks, so never on the main thread.
     *
     * @param stale the token that was refused or is running out
     * @return the token to use now, or null when the session can't go on and the user has to sign in
     */
    @Nullable
    public static String refreshBlocking(TokenStore tokens, @Nullable String stale) {
        synchronized (REFRESH_LOCK) {
            String current = tokens.getToken();
            // Another request may have got a new token while this one waited
            if (current != null && !current.equals(stale) && !tokens.expiresSoon()) {
                return current;
            }
            String refreshToken = tokens.getRefreshToken();
            if (refreshToken == null || !isSetUp()) {
                return null;
            }
            try {
                Response<SupabaseDtos.Session> response =
                        service().refresh(new SupabaseDtos.RefreshGrant(refreshToken)).execute();
                SupabaseDtos.Session session = response.body();
                if (response.isSuccessful() && session != null && session.accessToken != null) {
                    tokens.save(session.accessToken, session.refreshToken, expiryOf(session), null);
                    return session.accessToken;
                }
                // 4xx: the refresh token is used up or revoked. Otherwise Supabase had a problem.
                return response.code() >= 400 && response.code() < 500 ? null : current;
            } catch (IOException e) {
                // Offline: keep the token; the request will fail on its own
                return current;
            }
        }
    }

    /** What Supabase said went wrong, when it said something. */
    @Nullable
    public static String errorOf(Response<?> response) {
        ResponseBody body = response.errorBody();
        if (body == null) {
            return null;
        }
        try {
            JsonElement json = JsonParser.parseString(body.string());
            if (!json.isJsonObject()) {
                return null;
            }
            JsonObject object = json.getAsJsonObject();
            for (String key : new String[]{"msg", "error_description", "message", "error"}) {
                JsonElement value = object.get(key);
                if (value != null && value.isJsonPrimitive()) {
                    return value.getAsString();
                }
            }
        } catch (IOException | JsonParseException | IllegalStateException e) {
            return null;
        }
        return null;
    }
}
