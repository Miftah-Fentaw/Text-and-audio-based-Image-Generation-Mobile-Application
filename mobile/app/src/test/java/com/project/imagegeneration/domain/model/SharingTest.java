package com.project.imagegeneration.domain.model;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** Images shared in Explore, hearts, and making an image like another. */
public class SharingTest {

    private static PublicImage image(int hearts, boolean heartedWhenLoaded) {
        return new PublicImage("p1", "A fox in the snow", "people", "watercolor", "16:9", false, "flux", "FLUX",
                "http://x/full.png", null, hearts, heartedWhenLoaded, false, "u1", "Ada", null, "2026-12-15T10:00:00");
    }

    @Test
    public void heartCountFollowsTheUsersOwnHeart() {
        PublicImage notHearted = image(3, false);
        assertEquals(3, notHearted.favoriteCountWith(false));
        assertEquals(4, notHearted.favoriteCountWith(true));

        PublicImage hearted = image(3, true);
        assertEquals(3, hearted.favoriteCountWith(true));
        assertEquals(2, hearted.favoriteCountWith(false));
        assertEquals(0, image(0, true).favoriteCountWith(false));
    }

    @Test
    public void aSharedImageFallsBackToItsFullPictureForGrids() {
        assertEquals("http://x/full.png", image(0, false).getThumbnailUrl());
    }

    @Test
    public void usingAPromptKeepsItsChoicesButNotTheSharing() {
        GenerationRequest request = image(0, false).toRequest();
        assertEquals("A fox in the snow", request.getPrompt());
        assertEquals(ImageStyle.from("watercolor"), request.getStyle());
        assertEquals(AspectRatio.from("16:9"), request.getRatio());
        assertEquals("people", request.getNegativePrompt());
        assertEquals("flux", request.getModelId());
        assertNull(request.getShared());
    }

    @Test
    public void makingAgainLeavesSharingToTheUser() {
        HistoryItem shared = new HistoryItem("g1", "A whale in the sky", "http://x/g1.png", "2026-12-15T10:00:00",
                true, "photo", "9:16", " ", "http://x/g1-small.png", "imagen", "Imagen", true, 2);
        GenerationRequest request = GenerationRequest.from(shared);
        assertEquals("A whale in the sky", request.getPrompt());
        assertEquals("imagen", request.getModelId());
        assertTrue(request.isFromVoice());
        // Blank means nothing to leave out
        assertNull(request.getNegativePrompt());
        assertNull(request.getShared());
        assertEquals(Boolean.TRUE, request.with("flux", true).getShared());
        assertEquals("flux", request.with("flux", true).getModelId());
    }

    @Test
    public void changingAnImageKeepsTheRest() {
        HistoryItem item = new HistoryItem("g1", "A whale", "http://x/g1.png", "2026-12-15T10:00:00", false,
                null, null, null, "http://x/g1-small.png", "imagen", "Imagen", false, 1);
        HistoryItem shared = item.withPublic(true);
        assertTrue(shared.isPublic());
        assertFalse(item.isPublic());
        assertEquals("http://x/g1-small.png", shared.getThumbnailUrl());
        assertEquals("Imagen", shared.getModelName());
        assertEquals(0, item.withFavoriteCount(-1).getFavoriteCount());

        HistoryItem old = new HistoryItem("g2", "Old", "http://x/g2.png", "2026-12-15T10:00:00", false);
        assertEquals("http://x/g2.png", old.getThumbnailUrl());
    }
}
