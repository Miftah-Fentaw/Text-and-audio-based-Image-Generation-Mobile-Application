package media.mint.app.domain.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class ImageStyleTest {

    private final ImageStyle watercolor = new ImageStyle("watercolor", "Watercolor", "Soft washes of colour",
            "watercolor painting, soft washes", false, "https://example.com/watercolor.jpg");

    @After
    public void forgetStyles() {
        ImageStyle.offer(Collections.emptyList());
    }

    @Test
    public void autoKeepsThePrompt() {
        assertEquals("a fox", ImageStyle.auto().applyTo(" a fox "));
        assertTrue(ImageStyle.auto().isAuto());
    }

    @Test
    public void otherStylesAddTheirWords() {
        assertEquals("a fox, watercolor painting, soft washes", watercolor.applyTo("a fox "));
    }

    @Test
    public void theirWordsCanBeTakenOffAgain() {
        assertEquals("a fox", watercolor.removeFrom("a fox, Watercolor painting, soft washes"));
        assertEquals("a fox, at night", watercolor.removeFrom("a fox, at night"));
    }

    @Test
    public void offeredStylesAreFoundById() {
        ImageStyle.offer(Arrays.asList(ImageStyle.auto(), watercolor));
        assertEquals("Watercolor", ImageStyle.from("watercolor").getName());
        assertEquals("https://example.com/watercolor.jpg", ImageStyle.from(" watercolor ").getPictureUrl());
        assertEquals(2, ImageStyle.offered().size());
    }

    @Test
    public void aStyleTheServerNoLongerOffersStillHasAName() {
        ImageStyle old = ImageStyle.from("pixel_art");
        assertEquals("Pixel art", old.getName());
        assertEquals("a fox", old.applyTo("a fox"));
        assertEquals(ImageStyle.auto(), ImageStyle.from(null));
        assertEquals(ImageStyle.auto(), ImageStyle.from("  "));
    }
}
