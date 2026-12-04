package com.project.imagegeneration.util;

public class Constants {
    // 10.0.2.2 points to host machine localhost in Android Emulator
    public static final String BASE_URL = "http://10.0.2.2:8000/";
    public static final int CONNECT_TIMEOUT_SECONDS = 30;
    public static final int READ_TIMEOUT_SECONDS = 120;
    /** For loading a finished image. The default of 2.5 seconds is too short for a slow connection. */
    public static final int IMAGE_TIMEOUT_MS = 30_000;

    // How often, and how many times, to ask the server about an image that is still being made
    public static final long POLL_INTERVAL_MS = 2000;
    public static final int MAX_POLLS = 90;
}
