package com.project.imagegeneration.data.api;

import com.project.imagegeneration.BuildConfig;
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

/** Builds the connection to the server, again whenever its address changes in Settings. */
public final class ApiClient {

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
        // Not the bodies: they hold recordings and passwords
        logging.setLevel(BuildConfig.DEBUG ? HttpLoggingInterceptor.Level.BASIC : HttpLoggingInterceptor.Level.NONE);
        logging.redactHeader("Authorization");

        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(Constants.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(Constants.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .writeTimeout(Constants.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .addInterceptor(chain -> {
                    String token = tokens.getToken();
                    Request request = chain.request();
                    if (token != null) {
                        request = request.newBuilder().header("Authorization", "Bearer " + token).build();
                    }
                    Response response = chain.proceed(request);
                    // The server no longer accepts the session, for example because it ran out
                    if (response.code() == 401 && token != null) {
                        tokens.clear();
                        SessionEvents.expire();
                    }
                    return response;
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
}
