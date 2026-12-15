package com.project.imagegeneration.presentation.view.prompts;

import com.project.imagegeneration.domain.model.HistoryItem;
import com.project.imagegeneration.presentation.adapter.PromptAdapter;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;

public class PromptsGroupTest {

    private static HistoryItem item(String id, String prompt, String style) {
        return new HistoryItem(id, prompt, "http://x/" + id + ".png", "2026-12-15T10:00:00", false,
                style, "1:1", null);
    }

    @Test
    public void samePromptIsOneEntryCountedEachTime() {
        // Newest first, as the gallery keeps them
        List<PromptAdapter.Entry> entries = PromptsFragment.group(Arrays.asList(
                item("3", "A red fox, realistic photo", "photo"),
                item("2", "A lighthouse", "auto"),
                item("1", "a red fox", "auto")));
        assertEquals(2, entries.size());
        assertEquals("A red fox", entries.get(0).prompt);
        assertEquals(2, entries.get(0).uses);
        assertEquals("3", entries.get(0).latest.getId());
        assertEquals("A lighthouse", entries.get(1).prompt);
        assertEquals(1, entries.get(1).uses);
    }

    @Test
    public void emptyPromptsAreLeftOut() {
        assertEquals(0, PromptsFragment.group(Arrays.asList(item("1", "  ", "auto"))).size());
    }
}
