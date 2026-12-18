package com.project.imagegeneration.data.auth;

import androidx.annotation.Nullable;

import com.project.imagegeneration.BuildConfig;
import com.project.imagegeneration.data.local.AppPreferences;
import com.project.imagegeneration.data.local.TokenStore;
import com.project.imagegeneration.data.model.ApiDtos;
import com.project.imagegeneration.util.Constants;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Call;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.Body;
import retrofit2.http.POST;

/**
 * "Continue as test user" in debug builds: the server signs in a test user of its own, with no
 * Supabase or Google. The phone keeps a random key, and the same key is the same test user. There
 * is no refresh token: a test session is renewed by signing in again with the key.
 */
public final class TestSignIn {

    public interface Service {
        @POST("api/test-sign-in")
        Call<ApiDtos.TesterSession> signIn(@Body ApiDtos.TesterSignIn body);
    }

    private static final Object REFRESH_LOCK = new Object();
    private static Service service;
    private static String serviceUrl;

    private TestSignIn() {
    }

    /** Its own connection, without the session the main one adds to every request. */
    public static synchronized Service service(String url) {
        if (service == null || !url.equals(serviceUrl)) {
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(BuildConfig.DEBUG ? HttpLoggingInterceptor.Level.BASIC : HttpLoggingInterceptor.Level.NONE);
            OkHttpClient client = new OkHttpClient.Builder()
                    .connectTimeout(Constants.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .readTimeout(Constants.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .addInterceptor(logging)
                    .build();
            service = new Retrofit.Builder()
                    .baseUrl(url)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(Service.class);
            serviceUrl = url;
        }
        return service;
    }

    public static ApiDtos.TesterSignIn request(AppPreferences preferences) {
        return new ApiDtos.TesterSignIn(preferences.getTestUserKey());
    }

    /** When a test session runs out, in milliseconds since 1970. */
    public static long expiryOf(ApiDtos.TesterSession session) {
        return System.currentTimeMillis() + Math.max(60, session.expiresIn) * 1000L;
    }

    /**
     * Gets a new test session with the phone's key. Blocks, so never on the main thread. Also
     * needed after the server restarts, since it may sign test sessions with a new secret.
     *
     * @param stale the token that was refused or is running out
     * @return the token to use now, or null when the session can't go on and the user has to sign in
     */
    @Nullable
    public static String refreshBlocking(TokenStore tokens, AppPreferences preferences, @Nullable String stale) {
        synchronized (REFRESH_LOCK) {
            String current = tokens.getToken();
            // Another request may have got a new token while this one waited
            if (current != null && !current.equals(stale) && !tokens.expiresSoon()) {
                return current;
            }
            // Signed out meanwhile, or not a debug build: don't sign in again behind the user's back
            if (!tokens.isTestSession() || !BuildConfig.DEBUG) {
                return null;
            }
            try {
                Response<ApiDtos.TesterSession> response =
                        service(preferences.getServerUrl()).signIn(request(preferences)).execute();
                ApiDtos.TesterSession session = response.body();
                if (response.isSuccessful() && session != null && session.accessToken != null) {
                    tokens.saveTestSession(session.accessToken, expiryOf(session), null);
                    return session.accessToken;
                }
                // 4xx: the server turned test sign-in off. Otherwise it had a problem.
                return response.code() >= 400 && response.code() < 500 ? null : current;
            } catch (IOException e) {
                // Offline: keep the token; the request will fail on its own
                return current;
            }
        }
    }
}
