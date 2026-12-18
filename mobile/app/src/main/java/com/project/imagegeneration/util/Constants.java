package com.project.imagegeneration.util;

/** The addresses of the server and of Supabase are build settings, read from local.properties. */
public final class Constants {
    public static final int CONNECT_TIMEOUT_SECONDS = 30;
    public static final int READ_TIMEOUT_SECONDS = 120;
    /** For loading a finished image. The default of 2.5 seconds is too short for a slow connection. */
    public static final int IMAGE_TIMEOUT_MS = 30_000;

    // How often, and how many times, to ask the server about an image that is still being made
    public static final long POLL_INTERVAL_MS = 2000;
    public static final int MAX_POLLS = 90;

    /** The longest prompt, in characters. */
    public static final int MAX_PROMPT_LENGTH = 500;

    private Constants() {
    }
}
