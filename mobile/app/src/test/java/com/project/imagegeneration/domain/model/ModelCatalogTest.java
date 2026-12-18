package com.project.imagegeneration.domain.model;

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
            Arrays.asList(model("flux", "1:1", "16:9"), model("imagen"), model("demo")), "imagen", true);

    @Test
    public void picksTheChosenModelWhileTheServerOffersIt() {
        assertEquals("flux", catalog.pick("flux").getId());
    }

    @Test
    public void fallsBackToTheServersDefaultThenTheFirst() {
        assertEquals("imagen", catalog.pick("gone").getId());
        assertEquals("imagen", catalog.pick(null).getId());
        ModelCatalog noDefault = new ModelCatalog(Arrays.asList(model("flux"), model("demo")), null, false);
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
}
