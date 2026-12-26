package media.mint.app.data.api;

import androidx.annotation.Nullable;

import java.io.IOException;

/** A request that wasn't sent, or wasn't repeated, because of the session. */
public final class SessionException extends IOException {

    private final boolean ended;

    private SessionException(boolean ended, String message, @Nullable IOException cause) {
        super(message, cause);
        this.ended = ended;
    }

    /** The user has to sign in again. */
    static SessionException ended() {
        return new SessionException(true, "The session has ended", null);
    }

    /** The session couldn't be renewed right now. The user is still signed in. */
    static SessionException unavailable(@Nullable IOException cause) {
        return new SessionException(false, "The session couldn't be renewed now", cause);
    }

    public boolean isEnded() {
        return ended;
    }
}
