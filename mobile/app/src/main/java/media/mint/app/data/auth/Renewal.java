package media.mint.app.data.auth;

import androidx.annotation.Nullable;

import java.io.IOException;

/** How asking for a new access token went. */
public final class Renewal {

    public enum Outcome {
        /** There is a token to use */
        RENEWED,
        /** Supabase refused the session for good, and it has been removed from the phone */
        REFUSED,
        /** The user signed out, or in again, while this was asked */
        REPLACED,
        /** No connection, or Supabase had a problem. The session is kept, to try again later. */
        UNAVAILABLE
    }

    public final Outcome outcome;
    @Nullable
    public final String token;
    /** What stopped it when it was unavailable, if it was the connection */
    @Nullable
    public final IOException cause;

    private Renewal(Outcome outcome, @Nullable String token, @Nullable IOException cause) {
        this.outcome = outcome;
        this.token = token;
        this.cause = cause;
    }

    public static Renewal renewed(String token) {
        return new Renewal(Outcome.RENEWED, token, null);
    }

    public static Renewal refused() {
        return new Renewal(Outcome.REFUSED, null, null);
    }

    public static Renewal replaced() {
        return new Renewal(Outcome.REPLACED, null, null);
    }

    public static Renewal unavailable(@Nullable IOException cause) {
        return new Renewal(Outcome.UNAVAILABLE, null, cause);
    }
}
