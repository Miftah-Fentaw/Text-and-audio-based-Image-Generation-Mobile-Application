package com.project.imagegeneration.domain.usecase;

import java.util.List;
import java.util.TimeZone;

/** Picks the prompt of the day: the same all day on every phone, and never the same two days running. */
public final class DailyIdeas {

    public static final long DAY_MILLIS = 24L * 60 * 60 * 1000;

    private DailyIdeas() {
    }

    /** Days since 1 January 1970, counted in the given time zone. */
    public static long dayNumber(long millis, TimeZone zone) {
        return Math.floorDiv(millis + zone.getOffset(millis), DAY_MILLIS);
    }

    public static <T> T today(List<T> ideas) {
        return forDay(ideas, dayNumber(System.currentTimeMillis(), TimeZone.getDefault()));
    }

    /**
     * Walks through the list in steps that share no factor with its length, so every idea comes up once
     * before any comes back, and the order does not simply follow the list.
     */
    public static <T> T forDay(List<T> ideas, long day) {
        int size = ideas.size();
        long step = stepFor(size);
        return ideas.get((int) Math.floorMod(day * step, (long) size));
    }

    static int stepFor(int size) {
        int step = 5;
        while (greatestCommonDivisor(step, size) != 1) {
            step++;
        }
        return step;
    }

    private static int greatestCommonDivisor(int a, int b) {
        return b == 0 ? a : greatestCommonDivisor(b, a % b);
    }
}
