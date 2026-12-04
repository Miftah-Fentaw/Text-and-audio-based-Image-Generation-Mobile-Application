package com.project.imagegeneration.util;

import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Timestamps are ISO 8601 in UTC, like the created_at column of the backend. */
public final class Dates {

    private static final int SECONDS_LENGTH = "yyyy-MM-ddTHH:mm:ss".length();

    private Dates() {
    }

    public static String now() {
        return format().format(new Date()) + "Z";
    }

    /** Milliseconds since 1970, or 0 when the timestamp is missing or unreadable. */
    public static long parse(String timestamp) {
        if (timestamp == null || timestamp.length() < SECONDS_LENGTH) {
            return 0;
        }
        try {
            // Supabase may separate the date and time with a space
            return format().parse(timestamp.substring(0, SECONDS_LENGTH).replace(' ', 'T')).getTime();
        } catch (ParseException e) {
            return 0;
        }
    }

    public static String toDisplay(String timestamp) {
        long time = parse(timestamp);
        return time == 0 ? "" : DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(time));
    }

    // SimpleDateFormat is not thread safe, so it is not shared
    private static SimpleDateFormat format() {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return format;
    }
}
