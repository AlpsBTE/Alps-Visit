package com.alpsbte.visit.common.model;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegionTest {
    @Test
    void regionCounts() {
        assertEquals(9, Country.AT.regions().size());
        assertEquals(26, Country.CH.regions().size());
        assertTrue(Country.LI.regions().isEmpty());
    }

    @Test
    void identifiersAreUnique() {
        Set<String> seen = new HashSet<>();
        for (Region region : Region.values()) {
            assertTrue(seen.add(region.iso()), region.iso());
            assertTrue(seen.add(region.slug()), region.slug());
        }
    }

    @Test
    void slugsAreCommandSafe() {
        Arrays.stream(Region.values()).forEach(r -> assertTrue(r.slug().matches("[a-z-]+"), r.slug()));
    }

    @Test
    void parse() {
        assertEquals(Region.AT_9, Region.parse("wien", null));
        assertEquals(Region.AT_9, Region.parse("AT-9", null));
        assertEquals(Region.AT_9, Region.parse("9", Country.AT));
        assertNull(Region.parse("9", null));
        assertEquals(Region.CH_ZH, Region.parse("ZH", null));
        assertEquals(Region.CH_ZH, Region.parse("Zürich", null));
        assertEquals(Region.CH_ZH, Region.parse("zuerich", Country.CH));
        assertNull(Region.parse("zuerich", Country.AT));
        assertEquals(Region.CH_VS, Region.parse("Wallis", null));
        assertNull(Region.parse("bayern", null));
    }

    @Test
    void areaCodes() {
        assertEquals("AT-9", Area.of(Region.AT_9).code());
        assertEquals("LI", new Area(Country.LI, null).code());
        assertEquals(Area.of(Region.CH_BE), Area.fromCode("CH-BE"));
        assertEquals(new Area(Country.LI, null), Area.fromCode("LI"));
        assertNull(Area.fromCode("AT"));
        assertNull(Area.fromCode("DE"));
        assertThrows(IllegalArgumentException.class, () -> new Area(Country.AT, null));
        assertThrows(IllegalArgumentException.class, () -> new Area(Country.CH, Region.AT_1));
    }
}
