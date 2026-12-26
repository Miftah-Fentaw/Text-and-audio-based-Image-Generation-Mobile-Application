package media.mint.app.data.api;

import media.mint.app.BuildConfig;
import media.mint.app.data.auth.Renewal;
import media.mint.app.data.auth.SupabaseClient;
import media.mint.app.data.local.AppPreferences;
import media.mint.app.data.local.TokenStore;
import media.mint.app.util.Constants;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Builds the connection to the server, again whenever its address changes. {@link SessionGuard}
 * takes care of the session and {@link RetryInterceptor} of short drops.
 */
public final class ApiClient {

    private static final ExecutorService renewing = Executors.newSingleThreadExecutor();
    private static AppPreferences preferences;
    private static TokenStore tokens;
    private static ApiService service;
    private static OkHttpClient client;
    private static String serviceUrl;

    private ApiClient() {
    }

    public static void init(AppPreferences appPreferences, TokenStore tokenStore) {
        preferences = appPreferences;
        tokens = tokenStore;
    }

    /** The server's address in use now. */
    public static String address() {
        return preferences.getServerUrl();
    }

    public static synchronized ApiService service() {
        String url = address();
        if (service == null || !url.equals(serviceUrl)) {
            if (client != null) {
                // Nobody answers at the old address any more; don't wait for it
                client.dispatcher().cancelAll();
            }
            client = client();
            service = new Retrofit.Builder()
                    .baseUrl(url)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(ApiService.class);
            serviceUrl = url;
        }
        return service;
    }

    /** Gets a new access token in the background if the current one runs out soon, so no request has to wait for it. */
    public static void renewAhead() {
        renewing.execute(() -> {
            String token = tokens.getToken();
            if (token != null && tokens.expiresWithin(Constants.RENEW_AHEAD_MS)
                    && SupabaseClient.renew(tokens, token).outcome == Renewal.Outcome.REFUSED) {
                SessionEvents.expire();
            }
        });
    }

    private static OkHttpClient client() {
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        // Not the bodies: they hold recordings
        logging.setLevel(BuildConfig.DEBUG ? HttpLoggingInterceptor.Level.BASIC : HttpLoggingInterceptor.Level.NONE);
        logging.redactHeader("Authorization");
        SessionGuard session = new SessionGuard(tokens, stale -> SupabaseClient.renew(tokens, stale),
                SessionEvents::expire);

        return new OkHttpClient.Builder()
                .connectTimeout(Constants.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(Constants.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .writeTimeout(Constants.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .addInterceptor(session)
                .authenticator(session)
                .addInterceptor(new RetryInterceptor(Connectivity::hasNoNetwork, Thread::sleep))
                .addInterceptor(ApiClient::allowTimeToGenerate)
                .addInterceptor(logging)
                .addInterceptor(chain -> {
                    try {
                        Response response = chain.proceed(chain.request());
                        Connectivity.serverAnswered();
                        return response;
                    } catch (IOException e) {
                        if (!chain.call().isCanceled()) {
                            Connectivity.serverFailed();
                        }
                        throw e;
                    }
                })
                .build();
    }

    private static Response allowTimeToGenerate(Interceptor.Chain chain) throws IOException {
        if (chain.request().url().encodedPath().contains("/api/generate/")) {
            chain = chain.withReadTimeout(Constants.GENERATE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .withWriteTimeout(Constants.GENERATE_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        }
        return chain.proceed(chain.request());
    }
}
