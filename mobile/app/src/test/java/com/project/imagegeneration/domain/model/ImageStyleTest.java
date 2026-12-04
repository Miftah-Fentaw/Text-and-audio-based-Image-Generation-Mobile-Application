package com.project.imagegeneration.domain.model;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ImageStyleTest {

    @Test
    public void anyStyleKeepsThePrompt() {
        assertEquals("a fox", ImageStyle.ANY.applyTo(" a fox "));
    }

    @Test
    public void otherStylesAddTheirWords() {
        assertEquals("a fox, watercolor painting", ImageStyle.WATERCOLOR.applyTo("a fox "));
    }
}
