package com.alpsbte.visit.common.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NamesTest {
    @Test
    void normalizeIgnoresCaseAndAccents() {
        assertEquals("vienna", Names.normalize("vIeNNa"));
        assertEquals("zurich", Names.normalize("Zürich"));
        assertEquals("geneve", Names.normalize("Genève"));
        assertEquals("strasse", Names.normalize("Straße"));
        assertEquals("st. gallen", Names.normalize("  St. Gallen "));
    }

    @Test
    void validNames() {
        assertTrue(Names.isValid("Vienna"));
        assertTrue(Names.isValid("St.Gallen"));
        assertTrue(Names.isValid("Wien-Stephansplatz_2"));
        assertFalse(Names.isValid(""));
        assertFalse(Names.isValid("St. Gallen"));
        assertFalse(Names.isValid("Zürich"));
        assertFalse(Names.isValid("a+b"));
        assertFalse(Names.isValid("x".repeat(Names.MAX_NAME_LENGTH + 1)));
    }

    @Test
    void reservedNames() {
        assertTrue(Names.isReserved("Random"));
        assertTrue(Names.isReserved("help"));
        assertFalse(Names.isReserved("Vienna"));
    }
}
