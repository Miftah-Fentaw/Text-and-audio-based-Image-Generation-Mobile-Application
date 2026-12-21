package media.mint.app.data.api;

import com.google.gson.Gson;
import media.mint.app.data.model.ApiDtos;
import media.mint.app.domain.model.Activity;
import media.mint.app.domain.model.ActivityPage;
import media.mint.app.domain.model.AppContent;
import media.mint.app.domain.model.HistoryItem;
import media.mint.app.domain.model.Idea;
import media.mint.app.domain.model.ImageStyle;
import media.mint.app.domain.model.ModelCatalog;
import media.mint.app.domain.model.PublicImage;
import media.mint.app.domain.model.ReportedImage;
import media.mint.app.domain.model.User;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The server's JSON, as docs/api.md describes it, read into the app's models. */
public class MappersTest {

    private final Gson gson = new Gson();

    @Test
    public void readsTheHistoryAndKeepsOnlyFinishedImages() {
        ApiDtos.GenerationPage page = gson.fromJson("{\"items\": ["
                + "{\"id\": \"a\", \"status\": \"completed\", \"input_type\": \"audio\", \"prompt\": \"A fox\","
                + " \"negative_prompt\": null, \"style\": \"photo\", \"aspect_ratio\": \"3:4\","
                + " \"model\": {\"id\": \"flux-schnell\", \"name\": \"FLUX.1 schnell\", \"provider\": \"Replicate\"},"
                + " \"visibility\": \"public\", \"image_url\": \"https://img/a\", \"thumbnail_url\": \"https://img/a-small\","
                + " \"favorite_count\": 2, \"is_favorite\": true, \"created_at\": \"2026-12-15T10:00:00Z\"},"
                + "{\"id\": \"b\", \"status\": \"processing\", \"prompt\": \"A whale\", \"image_url\": null},"
                + "{\"id\": \"c\", \"status\": \"failed\", \"prompt\": \"A moon\", \"error_message\": \"No\"}"
                + "], \"next_cursor\": \"abc\"}", ApiDtos.GenerationPage.class);

        List<HistoryItem> items = Mappers.toItems(page.items);
        assertEquals(1, items.size());
        HistoryItem fox = items.get(0);
        assertEquals("a", fox.getId());
        assertEquals("A fox", fox.getPromptText());
        assertTrue(fox.isFromVoice());
        assertTrue(fox.isPublic());
        assertEquals("flux-schnell", fox.getModelId());
        assertEquals("FLUX.1 schnell", fox.getModelName());
        assertEquals("https://img/a-small", fox.getThumbnailUrl());
        assertEquals(2, fox.getFavoriteCount());
        assertEquals("abc", page.nextCursor);
    }

    @Test
    public void readsExploreAndSkipsImagesWithoutAPicture() {
        ApiDtos.FeedPage page = gson.fromJson("{\"items\": ["
                + "{\"id\": \"p\", \"prompt\": \"A lighthouse\", \"style\": \"watercolor\", \"aspect_ratio\": \"16:9\","
                + " \"input_type\": \"text\", \"model\": null, \"image_url\": \"https://img/p\", \"thumbnail_url\": \"\","
                + " \"favorite_count\": 5, \"is_favorite\": true, \"is_mine\": false,"
                + " \"author\": {\"id\": \"u\", \"name\": \"Grace\", \"avatar_url\": null},"
                + " \"published_at\": \"2026-12-15T10:00:00Z\"},"
                + "{\"id\": \"q\", \"prompt\": \"Broken\", \"image_url\": \"\"}"
                + "], \"next_cursor\": null}", ApiDtos.FeedPage.class);

        List<PublicImage> images = Mappers.toPublicImages(page.items);
        assertEquals(1, images.size());
        PublicImage lighthouse = images.get(0);
        assertEquals("Grace", lighthouse.getAuthorName());
        assertEquals("https://img/p", lighthouse.getThumbnailUrl());
        assertNull(lighthouse.getModelName());
        // The user's own heart is part of the 5
        assertEquals(4, lighthouse.favoriteCountWith(false));
        assertNull(page.nextCursor);
    }

    @Test
    public void readsWhoHeartedTheUsersImages() {
        ActivityPage page = Mappers.toActivityPage(gson.fromJson("{\"items\": ["
                + "{\"image_id\": \"i\", \"prompt\": \"A kite\", \"thumbnail_url\": \"https://img/i\","
                + " \"is_public\": false, \"by\": {\"id\": \"g\", \"name\": \"Grace\", \"avatar_url\": null},"
                + " \"at\": \"2026-12-15T10:00:00Z\"},"
                + "{\"image_id\": \"j\", \"prompt\": \"Gone\", \"by\": null}"
                + "], \"next_cursor\": \"more\"}", ApiDtos.ActivityPage.class));

        assertEquals(1, page.getItems().size());
        Activity heart = page.getItems().get(0);
        assertEquals("i", heart.getImageId());
        assertEquals("Grace", heart.getBy().getName());
        assertEquals("g", heart.getBy().getId());
        assertFalse(heart.isImagePublic());
        assertEquals("i/g", heart.getKey());
        assertEquals("more", page.getNextCursor());
    }

    @Test
    public void readsTheImagesTheUserReported() {
        List<ReportedImage> reported = Mappers.toReported(gson.fromJson("{\"items\": ["
                + "{\"image\": {\"id\": \"p\", \"prompt\": \"A poster\", \"image_url\": \"https://img/p\","
                + " \"thumbnail_url\": \"https://img/p-small\", \"author\": {\"id\": \"a\", \"name\": \"Ada\"}},"
                + " \"reason\": \"spam\", \"reported_at\": \"2026-12-15T10:00:00Z\"},"
                + "{\"image\": null, \"reason\": \"other\"}"
                + "]}", ApiDtos.ReportedList.class));

        assertEquals(1, reported.size());
        assertEquals("p", reported.get(0).getImage().getId());
        assertEquals("Ada", reported.get(0).getImage().getAuthorName());
        assertEquals("spam", reported.get(0).getReason());
        assertTrue(Mappers.toReported(null).isEmpty());
    }

    @Test
    public void readsTheModelsTheServerOffers() {
        ModelCatalog catalog = Mappers.toCatalog(gson.fromJson("{\"items\": ["
                + "{\"id\": \"imagen-4\", \"name\": \"Imagen 4\", \"description\": \"Google\", \"provider\": \"Google\","
                + " \"speed\": \"standard\", \"aspect_ratios\": [\"1:1\", \"16:9\"], \"supports_negative_prompt\": false},"
                + "{\"id\": \"sdxl\", \"name\": null}"
                + "], \"default\": \"imagen-4\", \"voice\": true}", ApiDtos.Models.class));

        assertEquals(2, catalog.getModels().size());
        assertEquals("imagen-4", catalog.pick(null).getId());
        assertFalse(catalog.find("imagen-4").supportsNegativePrompt());
        // A model without a name goes by its id
        assertEquals("sdxl", catalog.find("sdxl").getName());
        assertTrue(catalog.isVoiceOnServer());
        assertTrue(Mappers.toCatalog(null).isEmpty());
    }

    @Test
    public void readsTheSignedInUser() {
        User user = Mappers.toUser(gson.fromJson("{\"id\": \"u\", \"name\": \"Ada Lovelace\", \"email\": null,"
                + " \"avatar_url\": null, \"default_visibility\": \"public\"}", ApiDtos.Me.class));
        assertEquals("Ada", user.getFirstName());
        assertEquals("", user.getEmail());
        assertTrue(user.isDefaultPublic());
    }

    @Test
    public void writesSharingTheWayTheServerReadsIt() {
        assertEquals("{\"visibility\":\"public\"}", gson.toJson(new ApiDtos.Visibility(true)));
        assertEquals("{\"default_visibility\":\"private\"}", gson.toJson(new ApiDtos.MeUpdate(null, false)));
        assertEquals("{\"name\":\"Ada\"}", gson.toJson(new ApiDtos.MeUpdate("Ada", null)));
    }

    @Test
    public void readsTheContentAndSkipsBrokenRows() {
        ApiDtos.Content dto = gson.fromJson("{"
                + "\"themes\": [{\"id\": \"animals\", \"name\": \"Animals\", \"description\": \"Pets and wild ones\"}],"
                + "\"styles\": [{\"id\": \"auto\", \"name\": \"Auto\", \"prompt_words\": null, \"monochrome\": false,"
                + " \"picture_url\": null},"
                + " {\"id\": \"sketch\", \"name\": \"Sketch\", \"description\": \"Pencil on paper\","
                + " \"prompt_words\": \"pencil sketch\", \"monochrome\": true, \"picture_url\": \"https://img/sketch\"}],"
                + "\"ideas\": [{\"id\": \"fox\", \"title\": \"Reading fox\", \"prompt\": \"A fox reading\","
                + " \"theme\": \"animals\", \"style\": \"sketch\", \"aspect_ratio\": \"3:4\", \"tags\": [\"cozy\"],"
                + " \"picture_url\": \"https://img/fox\"},"
                + " {\"id\": \"broken\", \"title\": \"No prompt\"}],"
                + "\"tips\": [{\"id\": \"light\", \"title\": \"Name the light\", \"body\": \"Light sets the mood.\","
                + " \"before\": \"a fox\", \"after\": \"a fox at golden hour\"}],"
                + "\"prompt_words\": [{\"id\": \"subjects\", \"name\": \"Subjects\", \"kind\": \"subject\","
                + " \"words\": [\"a red fox\"]},"
                + " {\"id\": \"places\", \"name\": \"Place\", \"kind\": \"place\", \"words\": [\"in a forest\"]},"
                + " {\"id\": \"empty\", \"name\": \"Empty\", \"kind\": \"words\", \"words\": []}]"
                + "}", ApiDtos.Content.class);

        AppContent content = Mappers.toContent(dto);
        assertEquals(1, content.getThemes().size());
        assertEquals("Animals", content.findTheme("animals").getName());
        assertEquals(2, content.getStyles().size());
        ImageStyle sketch = content.getStyles().get(1);
        assertEquals("Sketch", sketch.getName());
        assertTrue(sketch.isMonochrome());
        assertEquals("a fox, pencil sketch", sketch.applyTo("a fox"));
        assertEquals(1, content.getIdeas().size());
        Idea fox = content.findIdea("fox");
        assertEquals("https://img/fox", fox.getPictureUrl());
        assertEquals("animals", fox.getThemeId());
        assertNull(content.findIdea("broken"));
        assertEquals("a fox at golden hour", content.getTips().get(0).getAfter());
        assertEquals(2, content.getPromptWords().size());
        assertTrue(content.getPromptWords().get(0).isSubjects());
        assertTrue(content.getPromptWords().get(1).isPlace());
        assertTrue(Mappers.toContent(null).isEmpty());
    }
}
