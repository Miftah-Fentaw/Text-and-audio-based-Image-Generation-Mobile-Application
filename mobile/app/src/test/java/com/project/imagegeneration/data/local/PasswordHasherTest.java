package com.project.imagegeneration.data.local;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PasswordHasherTest {

    @Test
    public void onlyTheRightPasswordMatches() {
        String stored = PasswordHasher.hash("correct horse");
        assertTrue(PasswordHasher.verify("correct horse", stored));
        assertFalse(PasswordHasher.verify("Correct horse", stored));
        assertFalse(PasswordHasher.verify("", stored));
    }

    @Test
    public void theSamePasswordIsStoredDifferentlyEachTime() {
        assertNotEquals(PasswordHasher.hash("correct horse"), PasswordHasher.hash("correct horse"));
    }

    @Test
    public void damagedHashesNeverMatch() {
        assertFalse(PasswordHasher.verify("correct horse", ""));
        assertFalse(PasswordHasher.verify("correct horse", "correct horse"));
    }
}
