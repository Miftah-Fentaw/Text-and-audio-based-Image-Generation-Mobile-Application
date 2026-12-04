package com.project.imagegeneration.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DatesTest {

    private static final long TIME = 1_700_000_000_000L;

    @Test
    public void readsTheFormatsTheServerMaySend() {
        assertEquals(TIME, Dates.parse("2023-11-14T22:13:20Z"));
        assertEquals(TIME, Dates.parse("2023-11-14T22:13:20.123456+00:00"));
        assertEquals(TIME, Dates.parse("2023-11-14 22:13:20+00"));
    }

    @Test
    public void unreadableTimestampsAreShownAsNothing() {
        for (String timestamp : new String[]{null, "", "yesterday", "not a date at all, sorry"}) {
            assertEquals(0, Dates.parse(timestamp));
            assertEquals("", Dates.toDisplay(timestamp));
        }
    }

    @Test
    public void nowCanBeReadBack() {
        assertTrue(Math.abs(System.currentTimeMillis() - Dates.parse(Dates.now())) < 5_000);
    }
}
