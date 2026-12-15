package com.project.imagegeneration.domain.usecase;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TimeZone;

public class DailyIdeasTest {

    private static final List<Integer> TWELVE = Arrays.asList(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11);

    @Test
    public void everyIdeaComesUpOnceBeforeAnyRepeats() {
        Set<Integer> seen = new HashSet<>();
        for (long day = 20_000; day < 20_012; day++) {
            seen.add(DailyIdeas.forDay(TWELVE, day));
        }
        assertEquals(12, seen.size());
    }

    @Test
    public void neverTheSameTwoDaysRunning() {
        for (int size = 2; size <= 30; size++) {
            List<Integer> ideas = TWELVE.size() >= size ? TWELVE.subList(0, size) : range(size);
            for (long day = -40; day < 400; day++) {
                assertNotEquals(DailyIdeas.forDay(ideas, day), DailyIdeas.forDay(ideas, day + 1));
            }
        }
    }

    @Test
    public void dayChangesAtLocalMidnight() {
        TimeZone addisAbaba = TimeZone.getTimeZone("Africa/Addis_Ababa");
        // 20:59 and 21:00 UTC on 15 December 2026 are 23:59 and 00:00 in Addis Ababa
        long beforeMidnight = 1_797_368_340_000L;
        long midnight = beforeMidnight + 60_000;
        assertEquals(DailyIdeas.dayNumber(beforeMidnight, addisAbaba) + 1, DailyIdeas.dayNumber(midnight, addisAbaba));
    }

    private static List<Integer> range(int size) {
        Integer[] values = new Integer[size];
        for (int i = 0; i < size; i++) {
            values[i] = i;
        }
        return Arrays.asList(values);
    }
}
