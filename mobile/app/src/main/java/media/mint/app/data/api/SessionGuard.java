package media.mint.app.data.api;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import media.mint.app.data.auth.Renewal;
import media.mint.app.data.local.TokenStore;

import java.io.IOException;

import okhttp3.Authenticator;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.Route;

/**
 * Puts the access token on every request, and gets a new one before it runs out or when the server
 * refuses it. Only a clear refusal ends the session: when there's no connection, or Supabase has a
 * problem, the request fails and the user stays signed in.
 */
final class SessionGuard implements Interceptor, Authenticator {

    private static final String BEARER = "Bearer ";

    interface Renewer {
        /** Blocks. @param stale the token that was refused or is running out */
        Renewal renew(String stale);
    }

    private final TokenStore tokens;
    private final Renewer renewer;
    private final Runnable onEnded;

    /** @param onEnded told, on any thread, when the user has to sign in again */
    SessionGuard(TokenStore tokens, Renewer renewer, Runnable onEnded) {
        this.tokens = tokens;
        this.renewer = renewer;
        this.onEnded = onEnded;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request request = chain.request();
        String token = tokens.getToken();
        if (token == null || isPublic(request.url().encodedPath())) {
            return chain.proceed(request);
        }
        if (tokens.expiresSoon()) {
            Renewal renewal = renew(token);
            if (renewal.outcome == Renewal.Outcome.RENEWED) {
                token = renewal.token;
            } else if (tokens.hasExpired()) {
                // The server would only refuse the old token
                throw SessionException.unavailable(renewal.cause);
            }
        }
        return chain.proceed(request.newBuilder().header("Authorization", BEARER + token).build());
    }

    /** The health check and the content are the same for everyone, so they don't depend on the session. */
    private static boolean isPublic(String path) {
        return path.endsWith("/") || path.endsWith("/api/content");
    }

    /** Asked for each 401. */
    @Nullable
    @Override
    public Request authenticate(@Nullable Route route, @NonNull Response response) throws IOException {
        String header = response.request().header("Authorization");
        if (header == null || !header.startsWith(BEARER)) {
            return null;
        }
        String sent = header.substring(BEARER.length());
        if (wasRefusedBefore(response)) {
            // A token fresh from Supabase was refused too, so another one won't help
            if (tokens.clearToken(sent)) {
                onEnded.run();
            }
            return null;
        }
        Renewal renewal = renew(sent);
        if (renewal.outcome == Renewal.Outcome.UNAVAILABLE) {
            throw SessionException.unavailable(renewal.cause);
        }
        return response.request().newBuilder().header("Authorization", BEARER + renewal.token).build();
    }

    /** Renewed or unavailable; otherwise the request can't go on. */
    private Renewal renew(String stale) throws SessionException {
        Renewal renewal = renewer.renew(stale);
        if (renewal.outcome == Renewal.Outcome.REFUSED) {
            onEnded.run();
            throw SessionException.ended();
        }
        if (renewal.outcome == Renewal.Outcome.REPLACED) {
            throw SessionException.ended();
        }
        return renewal;
    }

    private static boolean wasRefusedBefore(Response response) {
        for (Response prior = response.priorResponse(); prior != null; prior = prior.priorResponse()) {
            if (prior.code() == 401) {
                return true;
            }
        }
        return false;
    }
}
