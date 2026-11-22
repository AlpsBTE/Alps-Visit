package com.alpsbte.visit.velocity.data;

import com.alpsbte.visit.common.model.City;
import com.alpsbte.visit.common.model.Warp;
import com.alpsbte.visit.common.model.WarpIndex;
import com.alpsbte.visit.common.model.WarpLocation;
import com.alpsbte.visit.common.model.WarpSnapshot;
import com.alpsbte.visit.common.protocol.CityField;
import com.alpsbte.visit.common.protocol.ResultCode;
import com.alpsbte.visit.common.protocol.WarpField;
import com.alpsbte.visit.velocity.database.WarpPersistence;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WarpStoreTest {
    private static final WarpLocation HERE = new WarpLocation("Terra-1", "world", 1, 2, 3, 4, 5);
    private static final WarpLocation THERE = new WarpLocation("Terra-1", "world", 10, 20, 30, 0, 0);

    private FakePersistence persistence;
    private List<WarpSnapshot> published;
    private WarpStore store;

    @BeforeEach
    void setUp() throws SQLException {
        persistence = new FakePersistence();
        published = new ArrayList<>();
        store = new WarpStore(persistence, published::add);
        store.load();
    }

    private WarpIndex index() {
        return store.index();
    }

    @Test
    void createWarpAndMoveWithOverwrite() throws SQLException {
        assertEquals(ResultCode.WARP_CREATED, store.setWarp("Vienna", "AT-9", "Wien", HERE, false, UUID.randomUUID()).code());
        assertEquals(1, published.size());

        assertEquals(ResultCode.WARP_EXISTS, store.setWarp("vienna", "AT-9", "Wien", THERE, false, null).code());
        assertEquals(HERE, index().findWarp("Vienna").orElseThrow().location());

        assertEquals(ResultCode.WARP_MOVED, store.setWarp("VIENNA", "AT-9", "Wien", THERE, true, null).code());
        assertEquals(THERE, index().findWarp("Vienna").orElseThrow().location());
        assertEquals(THERE, persistence.warps.values().iterator().next().location());
        assertTrue(published.getLast().version() > published.getFirst().version());
    }

    @Test
    void validatesNewWarps() throws SQLException {
        assertEquals(ResultCode.NAME_INVALID, store.setWarp("St. Gallen", "CH-SG", "St. Gallen", HERE, false, null).code());
        assertEquals(ResultCode.NAME_RESERVED, store.setWarp("Random", "CH-SG", "x", HERE, false, null).code());
        assertEquals(ResultCode.INVALID_AREA, store.setWarp("Graz", "AT", "Graz", HERE, false, null).code());
        assertEquals(ResultCode.DISPLAY_NAME_INVALID, store.setWarp("Graz", "AT-6", " ", HERE, false, null).code());
        assertTrue(published.isEmpty());
    }

    @Test
    void namesAliasesAndCitiesShareOneNamespace() throws SQLException {
        store.setWarp("Stephansplatz", "AT-9", "Stephansplatz", HERE, false, null);
        store.createCity("Wien", "AT-9", "Wien");

        assertEquals(ResultCode.NAME_TAKEN, store.setWarp("wien", "AT-9", "x", HERE, false, null).code());
        assertEquals(ResultCode.NAME_TAKEN, store.createCity("STEPHANSPLATZ", "AT-9", "x").code());
        assertEquals(ResultCode.ALIAS_ADDED, store.alias("Stephansplatz", "Stephansdom", true).code());
        assertEquals(ResultCode.NAME_TAKEN, store.alias("Stephansplatz", "Wien", true).code());
        assertEquals(ResultCode.NAME_TAKEN, store.createCity("stephansdom", "AT-9", "x").code());
        assertEquals("Stephansplatz", index().findWarp("STEPHANSDOM").orElseThrow().name());

        assertEquals(ResultCode.ALIAS_REMOVED, store.alias("Stephansplatz", "stephansDOM", false).code());
        assertTrue(index().findWarp("Stephansdom").isEmpty());
        assertEquals(ResultCode.ALIAS_NOT_FOUND, store.alias("Stephansplatz", "Stephansdom", false).code());
    }

    @Test
    void cityAssignmentAndMainWarp() throws SQLException {
        store.createCity("Wien", "AT-9", "Wien");
        store.setWarp("Prater", "AT-6", "Prater", HERE, false, null);
        store.setWarp("Graz", "AT-6", "Graz", HERE, false, null);

        // assigning a warp to a city moves it to the city's area
        assertEquals(ResultCode.WARP_UPDATED, store.editWarp("Prater", WarpField.CITY, "wien", HERE).code());
        City wien = index().findCity("Wien").orElseThrow();
        Warp prater = index().findWarp("Prater").orElseThrow();
        assertEquals(wien.id(), prater.cityId());
        assertEquals(wien.area(), prater.area());

        assertEquals(ResultCode.WARP_NOT_IN_CITY, store.editCity("Wien", CityField.MAIN_WARP, "Graz").code());
        assertEquals(ResultCode.CITY_UPDATED, store.editCity("Wien", CityField.MAIN_WARP, "Prater").code());
        assertEquals(prater.id(), index().findCity("Wien").orElseThrow().mainWarpId());

        // moving the main warp to another area removes it from the city and unsets the main warp
        assertEquals(ResultCode.WARP_UPDATED, store.editWarp("Prater", WarpField.AREA, "AT-6", HERE).code());
        assertNull(index().findWarp("Prater").orElseThrow().cityId());
        assertNull(index().findCity("Wien").orElseThrow().mainWarpId());
    }

    @Test
    void movingACityMovesItsWarps() throws SQLException {
        store.createCity("Wien", "AT-9", "Wien");
        store.setWarp("Prater", "AT-9", "Prater", HERE, false, null);
        store.editWarp("Prater", WarpField.CITY, "Wien", HERE);

        assertEquals(ResultCode.CITY_UPDATED, store.editCity("Wien", CityField.AREA, "AT-3").code());
        assertEquals("AT-3", index().findWarp("Prater").orElseThrow().area().code());
        assertEquals("AT-3", persistence.warps.values().iterator().next().area().code());
    }

    @Test
    void deletingWarpsAndCities() throws SQLException {
        store.createCity("Wien", "AT-9", "Wien");
        store.setWarp("Prater", "AT-9", "Prater", HERE, false, null);
        store.setWarp("Donauinsel", "AT-9", "Donauinsel", HERE, false, null);
        store.editWarp("Prater", WarpField.CITY, "Wien", HERE);
        store.editWarp("Donauinsel", WarpField.CITY, "Wien", HERE);
        store.editCity("Wien", CityField.MAIN_WARP, "Prater");

        assertEquals(ResultCode.WARP_DELETED, store.deleteWarp("prater").code());
        assertNull(index().findCity("Wien").orElseThrow().mainWarpId());
        assertEquals(ResultCode.WARP_NOT_FOUND, store.deleteWarp("prater").code());

        assertEquals(ResultCode.CITY_DELETED, store.deleteCity("wien").code());
        assertNull(index().findWarp("Donauinsel").orElseThrow().cityId());
        assertTrue(index().cities().isEmpty());
    }

    @Test
    void renamingAndItems() throws SQLException {
        store.setWarp("Vienna", "AT-9", "Wien", HERE, false, null);
        store.setWarp("Graz", "AT-6", "Graz", HERE, false, null);
        assertEquals(ResultCode.NAME_TAKEN, store.editWarp("Vienna", WarpField.NAME, "graz", HERE).code());
        assertEquals(ResultCode.WARP_UPDATED, store.editWarp("Vienna", WarpField.NAME, "Wien", HERE).code());
        assertTrue(index().findWarp("Vienna").isEmpty());

        assertEquals(ResultCode.WARP_UPDATED, store.editWarp("Wien", WarpField.ITEM, "head(1234)", HERE).code());
        assertEquals("head(1234)", index().findWarp("Wien").orElseThrow().item());
        assertEquals(ResultCode.INVALID_VALUE, store.editWarp("Wien", WarpField.ITEM, "head(abc)", HERE).code());
        assertEquals(ResultCode.WARP_UPDATED, store.editWarp("Wien", WarpField.ITEM, "", HERE).code());
        assertNull(index().findWarp("Wien").orElseThrow().item());
    }

    /**
     * Stores everything in memory, like the database would.
     */
    private static final class FakePersistence implements WarpPersistence {
        private final Map<Integer, Warp> warps = new LinkedHashMap<>();
        private final Map<Integer, City> cities = new LinkedHashMap<>();
        private int nextId = 1;

        @Override
        public Loaded loadAll() {
            return new Loaded(new ArrayList<>(warps.values()), new ArrayList<>(cities.values()));
        }

        @Override
        public int insertWarp(Warp warp, UUID createdBy) {
            int id = nextId++;
            warps.put(id, new Warp(id, warp.name(), warp.displayName(), List.of(), warp.area(), warp.cityId(), warp.location(), warp.item()));
            return id;
        }

        @Override
        public void update(List<City> cities, List<Warp> warps) {
            cities.forEach(c -> this.cities.put(c.id(), c));
            warps.forEach(w -> this.warps.put(w.id(), w));
        }

        @Override
        public void deleteWarp(int warpId) {
            warps.remove(warpId);
        }

        @Override
        public void addAlias(int warpId, String alias) {}

        @Override
        public void removeAlias(int warpId, String alias) {}

        @Override
        public int insertCity(City city) {
            int id = nextId++;
            cities.put(id, new City(id, city.name(), city.displayName(), city.area(), city.mainWarpId(), city.item()));
            return id;
        }

        @Override
        public void deleteCity(int cityId) {
            cities.remove(cityId);
        }
    }
}
