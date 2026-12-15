package com.project.imagegeneration.domain.usecase;

import com.project.imagegeneration.domain.model.AspectRatio;
import com.project.imagegeneration.domain.model.GenerationRequest;
import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.domain.model.ImageStyle;
import com.project.imagegeneration.util.Dates;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;

/** Numbers about what the user made, for the stats screen. Worked out on the phone from the gallery. */
public class CreationStats {

    /** How many words the stats screen shows */
    static final int WORD_COUNT = 8;

    private static final Set<String> SMALL_WORDS = new HashSet<>(Arrays.asList(
            "the", "and", "with", "for", "from", "into", "onto", "over", "under", "that", "this", "its",
            "are", "was", "has", "have", "very", "some", "out", "off", "his", "her", "their", "our", "your",
            "like", "made", "full", "who", "while", "near", "next", "behind", "above", "below", "across",
            "through", "around", "inside", "lots", "many", "one", "two", "all"));

    public static class Count<T> {
        public final T value;
        public final int count;

        Count(T value, int count) {
            this.value = value;
            this.count = count;
        }
    }

    public final int total;
    public final int spoken;
    public final int favorites;
    /** Days in a row with an image, up to today, or up to yesterday when none was made today yet */
    public final int streak;
    /** Days with at least one image */
    public final int activeDays;
    /** Images on each of the last seven days; the last is today */
    public final int[] week;
    /** Most used first */
    public final List<Count<ImageStyle>> styles;
    public final List<Count<AspectRatio>> shapes;
    public final List<Count<String>> words;

    private CreationStats(int total, int spoken, int favorites, int streak, int activeDays, int[] week,
                          List<Count<ImageStyle>> styles, List<Count<AspectRatio>> shapes,
                          List<Count<String>> words) {
        this.total = total;
        this.spoken = spoken;
        this.favorites = favorites;
        this.streak = streak;
        this.activeDays = activeDays;
        this.week = week;
        this.styles = styles;
        this.shapes = shapes;
        this.words = words;
    }

    public int getTyped() {
        return total - spoken;
    }

    public static CreationStats from(List<HistoryItem> items, int favorites, long now, TimeZone zone) {
        long today = DailyIdeas.dayNumber(now, zone);
        int spoken = 0;
        int[] week = new int[7];
        Set<Long> days = new HashSet<>();
        Map<ImageStyle, Integer> styles = new LinkedHashMap<>();
        Map<AspectRatio, Integer> shapes = new LinkedHashMap<>();
        Map<String, Integer> words = new LinkedHashMap<>();

        for (HistoryItem item : items) {
            if (item.isFromVoice()) {
                spoken++;
            }
            long time = Dates.parse(item.getCreatedAt());
            if (time != 0) {
                long day = DailyIdeas.dayNumber(time, zone);
                days.add(day);
                long daysAgo = today - day;
                if (daysAgo >= 0 && daysAgo < 7) {
                    week[6 - (int) daysAgo]++;
                }
            }
            add(styles, item.getStyle());
            add(shapes, item.getRatio());
            // The prompt as typed, without the words the style added
            for (String word : words(GenerationRequest.from(item).getPrompt())) {
                add(words, word);
            }
        }

        // A streak is still going when nothing was made yet today
        long day = days.contains(today) ? today : today - 1;
        int streak = 0;
        while (days.contains(day)) {
            streak++;
            day--;
        }
        List<Count<String>> topWords = sorted(words);
        return new CreationStats(items.size(), spoken, favorites, streak, days.size(), week,
                sorted(styles), sorted(shapes), topWords.subList(0, Math.min(WORD_COUNT, topWords.size())));
    }

    /** The words of a prompt that say something: no small words, no numbers. */
    static List<String> words(String prompt) {
        List<String> words = new ArrayList<>();
        if (prompt == null) {
            return words;
        }
        for (String word : prompt.toLowerCase(Locale.ROOT).split("[^\\p{L}]+")) {
            if (word.length() >= 3 && !SMALL_WORDS.contains(word)) {
                words.add(word);
            }
        }
        return words;
    }

    private static <T> void add(Map<T, Integer> counts, T value) {
        Integer count = counts.get(value);
        counts.put(value, count == null ? 1 : count + 1);
    }

    /** Most first; equal counts keep the order they were first seen in, newest image first. */
    private static <T> List<Count<T>> sorted(Map<T, Integer> counts) {
        List<Count<T>> list = new ArrayList<>();
        for (Map.Entry<T, Integer> entry : counts.entrySet()) {
            list.add(new Count<>(entry.getKey(), entry.getValue()));
        }
        Collections.sort(list, (a, b) -> Integer.compare(b.count, a.count));
        return list;
    }
}
