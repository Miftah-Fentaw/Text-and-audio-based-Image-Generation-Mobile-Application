package com.project.imagegeneration.domain.model;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class IdeaTest {

    private final Idea fox = new Idea("fox", "Reading fox", "A fox with round glasses reading by candlelight",
            Theme.ANIMALS, ImageStyle.ILLUSTRATION, 0);

    @Test
    public void emptySearchMatchesEverythingInTheTheme() {
        assertTrue(fox.matches("", Theme.ALL));
        assertTrue(fox.matches("   ", Theme.ANIMALS));
        assertFalse(fox.matches("", Theme.SPACE));
    }

    @Test
    public void searchLooksAtTitleAndPromptInAnyCase() {
        assertTrue(fox.matches("READING", Theme.ALL));
        assertTrue(fox.matches("candle", Theme.ALL));
        assertFalse(fox.matches("whale", Theme.ALL));
    }

    @Test
    public void everyWordHasToMatch() {
        assertTrue(fox.matches(" glasses  fox ", Theme.ALL));
        assertFalse(fox.matches("fox whale", Theme.ALL));
    }

    @Test
    public void searchStaysInsideTheTheme() {
        assertFalse(fox.matches("fox", Theme.FOOD));
    }
}
