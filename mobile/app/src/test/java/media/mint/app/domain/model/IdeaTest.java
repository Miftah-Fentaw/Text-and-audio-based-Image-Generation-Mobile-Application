package media.mint.app.domain.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class IdeaTest {

    private final Idea fox = new Idea("fox", "Reading fox", "A fox with round glasses reading by candlelight",
            "animals", "illustration", "3:4", Arrays.asList("cozy", "books"), null);

    @Test
    public void emptySearchMatchesEverythingInTheTheme() {
        assertTrue(fox.matches("", null));
        assertTrue(fox.matches("   ", "animals"));
        assertFalse(fox.matches("", "space"));
    }

    @Test
    public void searchLooksAtTitlePromptAndTagsInAnyCase() {
        assertTrue(fox.matches("READING", null));
        assertTrue(fox.matches("candle", null));
        assertTrue(fox.matches("books", null));
        assertFalse(fox.matches("whale", null));
    }

    @Test
    public void everyWordHasToMatch() {
        assertTrue(fox.matches(" glasses  fox ", null));
        assertFalse(fox.matches("fox whale", null));
    }

    @Test
    public void searchStaysInsideTheTheme() {
        assertFalse(fox.matches("fox", "food"));
    }

    @Test
    public void itKeepsItsShapeAndStyle() {
        assertEquals(AspectRatio.from("3:4"), fox.getAspectRatio());
        assertEquals("illustration", fox.getStyle().getId());
    }

    @Test
    public void missingStyleAndShapeFallBack() {
        Idea plain = new Idea("plain", "Plain", "A plain prompt", null, null, null, null, null);
        assertTrue(plain.getStyle().isAuto());
        assertEquals(AspectRatio.from(null), plain.getAspectRatio());
        assertEquals(Collections.emptyList(), plain.getTags());
        assertTrue(plain.matches("plain", null));
    }
}
