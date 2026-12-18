package com.project.imagegeneration.data.api;

import com.project.imagegeneration.BuildConfig;
import com.project.imagegeneration.data.auth.SupabaseClient;
import com.project.imagegeneration.data.auth.TestSignIn;
import com.project.imagegeneration.data.local.AppPreferences;
import com.project.imagegeneration.data.local.TokenStore;
import com.project.imagegeneration.util.Constants;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Builds the connection to the server, again whenever its address changes in Settings. Every
 * request carries the session's access token, which is renewed before it runs out and once more
 * when the server refuses it.
 */
public final class ApiClient {

    private static final String BEARER = "Bearer ";
    private static AppPreferences preferences;
    private static TokenStore tokens;
    private static ApiService service;
    private static String serviceUrl;

    private ApiClient() {
    }

    public static void init(AppPreferences appPreferences, TokenStore tokenStore) {
        preferences = appPreferences;
        tokens = tokenStore;
    }

    public static synchronized ApiService service() {
        String url = preferences.getServerUrl();
        if (service == null || !url.equals(serviceUrl)) {
            service = build(url);
            serviceUrl = url;
        }
        return service;
    }

    private static ApiService build(String url) {
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        // Not the bodies: they hold recordings
        logging.setLevel(BuildConfig.DEBUG ? HttpLoggingInterceptor.Level.BASIC : HttpLoggingInterceptor.Level.NONE);
        logging.redactHeader("Authorization");

        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(Constants.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(Constants.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .writeTimeout(Constants.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .addInterceptor(chain -> {
                    String token = tokens.getToken();
                    if (token != null && tokens.expiresSoon()) {
                        String fresh = refresh(token);
                        token = fresh != null ? fresh : token;
                    }
                    Request request = chain.request();
                    if (token != null) {
                        request = request.newBuilder().header("Authorization", BEARER + token).build();
                    }
                    return chain.proceed(request);
                })
                // Asked once per 401: get a new token and try again, or end the session
                .authenticator((route, response) -> {
                    String sent = response.request().header("Authorization");
                    if (sent == null || !sent.startsWith(BEARER)) {
                        return null;
                    }
                    String fresh = priorCount(response) == 0 ? refresh(sent.substring(BEARER.length())) : null;
                    if (fresh == null || fresh.equals(sent.substring(BEARER.length()))) {
                        tokens.clear();
                        SessionEvents.expire();
                        return null;
                    }
                    return response.request().newBuilder().header("Authorization", BEARER + fresh).build();
                })
                .addInterceptor(logging)
                .build();

        return new Retrofit.Builder()
                .baseUrl(url)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService.class);
    }

    /** A new access token from Supabase, or for a test user from the server. Blocks. */
    private static String refresh(String stale) {
        return tokens.isTestSession()
                ? TestSignIn.refreshBlocking(tokens, preferences, stale)
                : SupabaseClient.refreshBlocking(tokens, stale);
    }

    private static int priorCount(Response response) {
        int count = 0;
        Response prior = response.priorResponse();
        while (prior != null) {
            count++;
            prior = prior.priorResponse();
        }
        return count;
    }
}
