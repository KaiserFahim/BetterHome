package com.bms.betterhome.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NamePolicyTest {
    @Test
    void acceptsOriginalSafeAlphabet() {
        assertTrue(NamePolicy.isValid("Home-2_nether"));
        assertEquals("home-2_nether", NamePolicy.normalize("Home-2_NETHER"));
    }

    @Test
    void rejectsMarkupTraversalWhitespaceAndOverlongInput() {
        assertFalse(NamePolicy.isValid("<red>home"));
        assertFalse(NamePolicy.isValid("../home"));
        assertFalse(NamePolicy.isValid("my home"));
        assertFalse(NamePolicy.isValid("a".repeat(25)));
        assertFalse(NamePolicy.isValid(""));
    }
}
