package com.project.imagegeneration.domain.usecase;

import com.project.imagegeneration.domain.model.AspectRatio;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.model.ImageStyle;

import org.junit.Test;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.util.Arrays;
import java.util.Collections;
import java.util.TimeZone;

public class CreationStatsTest {

    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");
    /** 15 December 2026, 12:00 UTC */
    private static final long NOW = 1_797_336_000_000L;

    private static HistoryItem item(String id, String prompt, String date, boolean spoken, String style, String ratio) {
        return new HistoryItem(id, prompt, "http://x/" + id + ".png", date + "T10:00:00", spoken, style, ratio, null);
    }

    @Test
    public void countsSpokenDaysAndTheWeek() {
        CreationStats stats = CreationStats.from(Arrays.asList(
                item("5", "A red fox in the snow", "2026-12-15", true, "photo", "1:1"),
                item("4", "A fox and a moon", "2026-12-15", false, "comic", "16:9"),
                item("3", "A lighthouse", "2026-12-14", false, "photo", "1:1"),
                item("2", "A lighthouse at night", "2026-12-13", true, "auto", "3:4"),
                item("1", "A garden", "2026-12-01", false, "photo", "1:1")), 2, NOW, UTC);

        assertEquals(5, stats.total);
        assertEquals(2, stats.spoken);
        assertEquals(3, stats.getTyped());
        assertEquals(2, stats.favorites);
        assertEquals(4, stats.activeDays);
        assertEquals(3, stats.streak);
        assertArrayEquals(new int[]{0, 0, 0, 0, 1, 1, 2}, stats.week);
        assertEquals(ImageStyle.PHOTO, stats.styles.get(0).value);
        assertEquals(3, stats.styles.get(0).count);
        assertEquals(AspectRatio.SQUARE, stats.shapes.get(0).value);
        assertEquals("fox", stats.words.get(0).value);
        assertEquals(2, stats.words.get(0).count);
    }

    @Test
    public void streakLastsUntilTheEndOfToday() {
        CreationStats stats = CreationStats.from(Arrays.asList(
                item("2", "A boat", "2026-12-14", false, "auto", "1:1"),
                item("1", "A boat", "2026-12-13", false, "auto", "1:1")), 0, NOW, UTC);
        assertEquals(2, stats.streak);

        CreationStats broken = CreationStats.from(Collections.singletonList(
                item("1", "A boat", "2026-12-12", false, "auto", "1:1")), 0, NOW, UTC);
        assertEquals(0, broken.streak);
    }

    @Test
    public void smallWordsAreLeftOut() {
        assertEquals(Arrays.asList("red", "fox", "snowy", "forest", "trees"),
                CreationStats.words("A red fox in the snowy forest, with 3 trees"));
        assertFalse(CreationStats.words("the and with").iterator().hasNext());
    }
}
