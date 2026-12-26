package media.mint.app.data.auth;

import androidx.annotation.Nullable;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import media.mint.app.BuildConfig;
import media.mint.app.data.local.TokenStore;
import media.mint.app.data.model.SupabaseDtos;
import media.mint.app.util.Constants;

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
 * from mobile/.env (see docs/development.md). The anon key is public by design.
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
                    .readTimeout(Constants.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    // Requests to the server wait for a new token, so this mustn't drag on
                    .callTimeout(Constants.SIGN_IN_TIMEOUT_SECONDS, TimeUnit.SECONDS)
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

    /**
     * When a session runs out, in milliseconds since 1970 by this phone's clock. Counted from now
     * when possible, so a clock that is wrong doesn't make every token look used up.
     */
    public static long expiryOf(SupabaseDtos.Session session) {
        if (session.expiresIn > 0) {
            return System.currentTimeMillis() + session.expiresIn * 1000L;
        }
        return session.expiresAt > 0 ? session.expiresAt * 1000L : System.currentTimeMillis() + 60_000L;
    }

    /**
     * Gets a new access token with the refresh token. Blocks, so never on the main thread. Requests
     * that need one at the same time wait for each other and share it.
     *
     * @param stale the token that was refused or is running out
     */
    public static Renewal renew(TokenStore tokens, String stale) {
        return renew(tokens, stale, isSetUp() ? service() : null);
    }

    static Renewal renew(TokenStore tokens, String stale, @Nullable SupabaseService supabase) {
        synchronized (REFRESH_LOCK) {
            String current = tokens.getToken();
            if (current == null) {
                return Renewal.replaced();
            }
            // Another request may have got a new token while this one waited
            if (!current.equals(stale) && !tokens.expiresSoon()) {
                return Renewal.renewed(current);
            }
            String refreshToken = tokens.getRefreshToken();
            if (refreshToken == null || supabase == null) {
                return tokens.clearToken(current) ? Renewal.refused() : Renewal.replaced();
            }
            try {
                Response<SupabaseDtos.Session> response =
                        supabase.refresh(new SupabaseDtos.RefreshGrant(refreshToken)).execute();
                SupabaseDtos.Session session = response.body();
                if (response.isSuccessful() && session != null && session.accessToken != null) {
                    return tokens.renew(refreshToken, session.accessToken, session.refreshToken, expiryOf(session))
                            ? Renewal.renewed(session.accessToken) : Renewal.replaced();
                }
                if (!isRefusal(response.code())) {
                    return Renewal.unavailable(null);
                }
                return tokens.clearToken(current) ? Renewal.refused() : Renewal.replaced();
            } catch (IOException e) {
                return Renewal.unavailable(e);
            } catch (JsonParseException e) {
                // A Wi-Fi sign-in page, for one, answers in Supabase's place
                return Renewal.unavailable(null);
            }
        }
    }

    /**
     * Whether Supabase means that the session is over: used up, revoked, or its user is gone. Other
     * answers, such as 429 or 500, pass. 401 is about the app's key, not about the user.
     */
    static boolean isRefusal(int code) {
        return code == 400 || code == 403 || code == 422;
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
