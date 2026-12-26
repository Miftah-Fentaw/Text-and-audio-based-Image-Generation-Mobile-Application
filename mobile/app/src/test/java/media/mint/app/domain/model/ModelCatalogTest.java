package media.mint.app.domain.model;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ModelCatalogTest {

    private static AiModel model(String id, String... ratios) {
        return new AiModel(id, id.toUpperCase(), "", "Provider", "fast", Arrays.asList(ratios), true);
    }

    private final ModelCatalog catalog = new ModelCatalog(
            Arrays.asList(model("flux", "1:1", "16:9"), model("imagen"), model("sdxl")), "imagen", true);

    @Test
    public void picksTheChosenModelWhileTheServerOffersIt() {
        assertEquals("flux", catalog.pick("flux").getId());
    }

    @Test
    public void fallsBackToTheServersDefaultThenTheFirst() {
        assertEquals("imagen", catalog.pick("gone").getId());
        assertEquals("imagen", catalog.pick(null).getId());
        ModelCatalog noDefault = new ModelCatalog(Arrays.asList(model("flux"), model("sdxl")), null, false);
        assertEquals("flux", noDefault.pick("gone").getId());
    }

    @Test
    public void hasNothingToPickWhenEmpty() {
        ModelCatalog empty = new ModelCatalog(Collections.emptyList(), "imagen", false);
        assertTrue(empty.isEmpty());
        assertNull(empty.pick("imagen"));
        assertNull(empty.find("imagen"));
    }

    @Test
    public void knowsWhichShapesAModelMakes() {
        AiModel flux = catalog.find("flux");
        assertTrue(flux.supports(AspectRatio.from("16:9")));
        assertFalse(flux.supports(AspectRatio.from("9:16")));
        // A model that lists no shapes takes any
        assertTrue(catalog.find("imagen").supports(AspectRatio.from("9:16")));
    }

    @Test
    public void listsTheReadyModelsFirstInTheServersOrder() {
        AiModel locked = new AiModel("gpt", "GPT", "", "OpenAI", "slow", null, false, false, "OPENAI_API_KEY");
        ModelCatalog mixed = new ModelCatalog(Arrays.asList(locked, model("flux"), model("sdxl")), null, false);
        assertEquals("flux", mixed.getReadyFirst().get(0).getId());
        assertEquals("sdxl", mixed.getReadyFirst().get(1).getId());
        assertEquals("gpt", mixed.getReadyFirst().get(2).getId());
        assertEquals("gpt", mixed.getModels().get(0).getId());
    }
}
