package com.alpsbte.visit.common.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WarpIndexTest {
    private static final Area VIENNA = Area.of(Region.AT_9);
    private static final Area ZURICH = Area.of(Region.CH_ZH);
    private static final Area LIECHTENSTEIN = new Area(Country.LI, null);
    private static final WarpLocation LOC = new WarpLocation("Terra-1", "world", 0, 64, 0, 0, 0);

    private static final City WIEN = new City(1, "Wien", "Wien", VIENNA, 11, null);
    private static final Warp STEPHANSPLATZ = new Warp(10, "Stephansplatz", "Stephansplatz", List.of("Stephansdom"), VIENNA, 1, LOC, null);
    private static final Warp PRATER = new Warp(11, "Prater", "Prater", List.of(), VIENNA, 1, LOC, null);
    private static final Warp DONAUINSEL = new Warp(12, "Donauinsel", "Donauinsel", List.of(), VIENNA, null, LOC, null);
    private static final Warp ZUERICH_HB = new Warp(20, "ZurichHB", "Zürich HB", List.of("HB"), ZURICH, null, LOC, null);
    private static final Warp VADUZ = new Warp(30, "Vaduz", "Vaduz", List.of(), LIECHTENSTEIN, null, LOC, null);

    private final WarpIndex index = new WarpIndex(new WarpSnapshot(1, List.of(STEPHANSPLATZ, PRATER, DONAUINSEL, ZUERICH_HB, VADUZ), List.of(WIEN)));

    @Test
    void resolvesWarpByNameCaseInsensitive() {
        assertEquals(new WarpIndex.Resolution.WarpMatch(VADUZ), index.resolve("vAdUz"));
    }

    @Test
    void resolvesWarpByAlias() {
        assertEquals(new WarpIndex.Resolution.WarpMatch(STEPHANSPLATZ), index.resolve("stephansdom"));
    }

    @Test
    void resolvesCity() {
        assertEquals(new WarpIndex.Resolution.CityMatch(WIEN), index.resolve("WIEN"));
    }

    @Test
    void fallsBackToSearch() {
        WarpIndex.Resolution resolution = index.resolve("zür");
        WarpIndex.Resolution.SearchResults results = assertInstanceOf(WarpIndex.Resolution.SearchResults.class, resolution);
        assertEquals(List.of(ZUERICH_HB), results.results());
        assertInstanceOf(WarpIndex.Resolution.NoMatch.class, index.resolve("berlin"));
    }

    @Test
    void searchPrefersPrefixMatchesAndCollapsesCityWarps() {
        // "a" prefixes nothing; contains matches everything with an "a"
        List<Destination> results = index.search("Pra");
        assertEquals(List.of(PRATER), results);
        // the city matches "wien", so its warps would be represented by the city
        assertEquals(List.of(WIEN), index.search("wie"));
    }

    @Test
    void destinationsListCitiesBeforeLooseWarps() {
        assertEquals(List.of(WIEN, DONAUINSEL), index.destinations(VIENNA));
        assertEquals(List.of(VADUZ), index.destinations(LIECHTENSTEIN));
    }

    @Test
    void completionListsCitiesBeforeWarps() {
        assertEquals(List.of("Wien", "Donauinsel", "Prater", "Stephansplatz", "Vaduz", "ZurichHB"), index.completionNames());
    }

    @Test
    void cityWarpsListMainWarpFirst() {
        assertEquals(List.of(PRATER, STEPHANSPLATZ), index.warpsOfCity(WIEN));
        assertEquals(PRATER, index.mainWarp(WIEN).orElseThrow());
    }

    @Test
    void sharedNamespace() {
        assertTrue(index.isNameTaken("wien", null, null));
        assertTrue(index.isNameTaken("HB", null, null));
        assertTrue(index.isNameTaken("prater", null, null));
        assertFalse(index.isNameTaken("prater", 11, null));
        assertFalse(index.isNameTaken("wien", null, 1));
        assertFalse(index.isNameTaken("Graz", null, null));
    }

    @Test
    void warpsInScope() {
        assertEquals(List.of(STEPHANSPLATZ, PRATER, DONAUINSEL), index.warpsIn(VIENNA));
        assertEquals(List.of(STEPHANSPLATZ, PRATER, DONAUINSEL), index.warpsIn(Country.AT));
        assertEquals(List.of(VADUZ), index.warpsIn(LIECHTENSTEIN));
        assertEquals(List.of(), index.warpsIn(Area.of(Region.CH_BE)));
    }

    @Test
    void warpsOfDestinationsExpandCities() {
        assertEquals(List.of(PRATER, STEPHANSPLATZ, VADUZ), index.warpsOf(List.of(PRATER, WIEN, VADUZ)));
    }

    @Test
    void counts() {
        assertEquals(3, index.warpCount(VIENNA));
        assertEquals(3, index.warpCount(Country.AT));
        assertEquals(1, index.warpCount(Country.CH));
    }
}
