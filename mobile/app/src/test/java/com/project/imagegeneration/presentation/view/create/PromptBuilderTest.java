package com.project.imagegeneration.presentation.view.create;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class PromptBuilderTest {

    @Test
    public void placeFollowsTheSubjectAndOtherWordsAreListed() {
        String prompt = PromptBuilderFragment.join("a red fox",
                new String[]{"in a misty forest", "moonlight", null, "warm colors", null, null});
        assertEquals("A red fox in a misty forest, moonlight, warm colors", prompt);
    }

    @Test
    public void wordsWithoutASubjectStillReadAsAPrompt() {
        assertEquals("Moonlight, calm mood",
                PromptBuilderFragment.join("  ", new String[]{null, "moonlight", "calm mood"}));
    }

    @Test
    public void nothingChosenIsEmpty() {
        assertEquals("", PromptBuilderFragment.join("", new String[]{null, null}));
    }
}
