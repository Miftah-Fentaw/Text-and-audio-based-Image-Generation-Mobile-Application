package com.project.imagegeneration.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ValidatorsTest {

    @Test
    public void acceptsNormalEmails() {
        assertTrue(Validators.isEmail("sample@gmail.com"));
        assertTrue(Validators.isEmail(" first.last+tag@mail.example.org "));
    }

    @Test
    public void rejectsIncompleteEmails() {
        for (String text : new String[]{"", "sample", "sample@", "@gmail.com", "sample@gmail", "a b@gmail.com", "a@b..com"}) {
            assertFalse(text, Validators.isEmail(text));
        }
    }

    @Test
    public void passwordsNeedEightCharacters() {
        assertFalse(Validators.isLongEnough("1234567"));
        assertTrue(Validators.isLongEnough("12345678"));
    }
}
