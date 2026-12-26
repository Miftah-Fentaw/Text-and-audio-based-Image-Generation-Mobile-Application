package media.mint.app.util;

/** The addresses of the server and of Supabase are build settings, read from mobile/.env. */
public final class Constants {
    public static final int CONNECT_TIMEOUT_SECONDS = 10;
    /** The longest silence while waiting for an answer */
    public static final int READ_TIMEOUT_SECONDS = 20;
    /** The same when sending a recording or a prompt, which the server may work on before it answers */
    public static final int GENERATE_TIMEOUT_SECONDS = 120;
    /** For a whole request to Supabase */
    public static final int SIGN_IN_TIMEOUT_SECONDS = 25;
    /** A new access token is fetched this long before the old one runs out, when the app is opened */
    public static final long RENEW_AHEAD_MS = 10 * 60_000L;
    /** For loading a finished image. The default of 2.5 seconds is too short for a slow connection. */
    public static final int IMAGE_TIMEOUT_MS = 30_000;

    // How often, and how many times, to ask the server about an image that is still being made
    public static final long POLL_INTERVAL_MS = 2000;
    public static final int MAX_POLLS = 90;
    /** Without an answer, the app asks less and less often, up to this */
    public static final long LONGEST_POLL_INTERVAL_MS = 8000;
    /** After this the app stops asking; the image still lands in the gallery */
    public static final long FOLLOW_LIMIT_MS = 5 * 60_000L;

    /** The longest prompt, in characters. */
    public static final int MAX_PROMPT_LENGTH = 500;

    private Constants() {
    }
}
