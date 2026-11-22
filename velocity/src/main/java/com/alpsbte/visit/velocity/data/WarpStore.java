package com.alpsbte.visit.velocity.data;

import com.alpsbte.visit.common.model.Area;
import com.alpsbte.visit.common.model.City;
import com.alpsbte.visit.common.model.Warp;
import com.alpsbte.visit.common.model.WarpIndex;
import com.alpsbte.visit.common.model.WarpLocation;
import com.alpsbte.visit.common.model.WarpSnapshot;
import com.alpsbte.visit.common.protocol.CityField;
import com.alpsbte.visit.common.protocol.ResultCode;
import com.alpsbte.visit.common.protocol.WarpField;
import com.alpsbte.visit.common.util.Names;
import com.alpsbte.visit.velocity.database.WarpPersistence;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Authoritative in-memory copy of all warps and cities, backed by the database.
 * <p>
 * All mutations are validated here, written to the database first and then applied in memory.
 * After every change a new {@link WarpSnapshot} with a higher version is published.
 */
public final class WarpStore {
    private static final Pattern ITEM_PATTERN = Pattern.compile("[A-Za-z0-9_]+|head\\(\\d+\\)");

    private final WarpPersistence repository;
    private final Consumer<WarpSnapshot> onChange;

    private final Map<Integer, Warp> warps = new LinkedHashMap<>();
    private final Map<Integer, City> cities = new LinkedHashMap<>();
    private long version = System.currentTimeMillis();
    private volatile WarpIndex index = new WarpIndex(WarpSnapshot.EMPTY);

    /**
     * @param onChange called with the new snapshot after every successful change
     */
    public WarpStore(@NotNull WarpPersistence repository, @NotNull Consumer<WarpSnapshot> onChange) {
        this.repository = repository;
        this.onChange = onChange;
    }

    public synchronized void load() throws SQLException {
        WarpPersistence.Loaded loaded = repository.loadAll();
        warps.clear();
        cities.clear();
        loaded.warps().forEach(w -> warps.put(w.id(), w));
        loaded.cities().forEach(c -> cities.put(c.id(), c));
        rebuild();
    }

    /**
     * @return the current, immutable index (safe to use from any thread)
     */
    public @NotNull WarpIndex index() {
        return index;
    }

    // ---------------------------------------------------------------- warps

    /**
     * Creates a warp, or moves an existing warp (same name) to the given location if {@code overwrite} is set.
     */
    public synchronized @NotNull Outcome setWarp(@NotNull String name, @NotNull String areaCode, @NotNull String displayName,
                                                 @NotNull WarpLocation location, boolean overwrite, @Nullable UUID createdBy) throws SQLException {
        Optional<Warp> existing = warpByExactName(name);
        if (existing.isPresent()) {
            if (!overwrite) return Outcome.of(ResultCode.WARP_EXISTS, existing.get().name());
            Warp moved = withLocation(existing.get(), location);
            repository.update(List.of(), List.of(moved));
            warps.put(moved.id(), moved);
            publish();
            return Outcome.of(ResultCode.WARP_MOVED, moved.name());
        }

        Outcome invalid = validateNewName(name, null, null);
        if (invalid != null) return invalid;
        if (!Names.isValidDisplayName(displayName)) return Outcome.of(ResultCode.DISPLAY_NAME_INVALID, displayName);
        Area area = Area.fromCode(areaCode);
        if (area == null) return Outcome.of(ResultCode.INVALID_AREA, areaCode);

        Warp warp = new Warp(0, name, displayName.trim(), List.of(), area, null, location, null);
        int id = repository.insertWarp(warp, createdBy);
        warp = new Warp(id, warp.name(), warp.displayName(), List.of(), area, null, location, null);
        warps.put(id, warp);
        publish();
        return Outcome.of(ResultCode.WARP_CREATED, warp.name());
    }

    public synchronized @NotNull Outcome deleteWarp(@NotNull String name) throws SQLException {
        Optional<Warp> warp = warpByExactName(name);
        if (warp.isEmpty()) return Outcome.of(ResultCode.WARP_NOT_FOUND, name);

        repository.deleteWarp(warp.get().id());
        warps.remove(warp.get().id());
        cities.replaceAll((id, city) -> isMainWarp(city, warp.get()) ? withMainWarp(city, null) : city);
        publish();
        return Outcome.of(ResultCode.WARP_DELETED, warp.get().name());
    }

    public synchronized @NotNull Outcome editWarp(@NotNull String name, @NotNull WarpField field, @NotNull String value,
                                                  @NotNull WarpLocation location) throws SQLException {
        Optional<Warp> found = index.findWarp(name);
        if (found.isEmpty()) return Outcome.of(ResultCode.WARP_NOT_FOUND, name);
        Warp warp = found.get();
        String trimmed = value.trim();

        Warp updated;
        List<City> changedCities = new ArrayList<>();
        switch (field) {
            case NAME -> {
                Outcome invalid = validateNewName(trimmed, warp.id(), null);
                if (invalid != null) return invalid;
                updated = new Warp(warp.id(), trimmed, warp.displayName(), warp.aliases(), warp.area(), warp.cityId(), warp.location(), warp.item());
            }
            case DISPLAY_NAME -> {
                if (!Names.isValidDisplayName(trimmed)) return Outcome.of(ResultCode.DISPLAY_NAME_INVALID, trimmed);
                updated = new Warp(warp.id(), warp.name(), trimmed, warp.aliases(), warp.area(), warp.cityId(), warp.location(), warp.item());
            }
            case AREA -> {
                Area area = Area.fromCode(trimmed);
                if (area == null) return Outcome.of(ResultCode.INVALID_AREA, trimmed);
                City city = warp.cityId() == null ? null : cities.get(warp.cityId());
                Integer cityId = city != null && city.area().equals(area) ? city.id() : null;
                if (city != null && cityId == null && isMainWarp(city, warp)) changedCities.add(withMainWarp(city, null));
                updated = new Warp(warp.id(), warp.name(), warp.displayName(), warp.aliases(), area, cityId, warp.location(), warp.item());
            }
            case CITY -> {
                City oldCity = warp.cityId() == null ? null : cities.get(warp.cityId());
                if (trimmed.isEmpty()) {
                    updated = new Warp(warp.id(), warp.name(), warp.displayName(), warp.aliases(), warp.area(), null, warp.location(), warp.item());
                } else {
                    Optional<City> city = index.findCity(trimmed);
                    if (city.isEmpty()) return Outcome.of(ResultCode.CITY_NOT_FOUND, trimmed);
                    updated = new Warp(warp.id(), warp.name(), warp.displayName(), warp.aliases(), city.get().area(), city.get().id(), warp.location(), warp.item());
                }
                if (oldCity != null && isMainWarp(oldCity, warp) && (updated.cityId() == null || updated.cityId() != oldCity.id())) {
                    changedCities.add(withMainWarp(oldCity, null));
                }
            }
            case ITEM -> {
                String item = parseItem(trimmed);
                if (item == null && !trimmed.isEmpty()) return Outcome.of(ResultCode.INVALID_VALUE, trimmed);
                updated = new Warp(warp.id(), warp.name(), warp.displayName(), warp.aliases(), warp.area(), warp.cityId(), warp.location(), item);
            }
            case LOCATION -> updated = withLocation(warp, location);
            default -> throw new IllegalStateException("Unhandled field " + field);
        }

        repository.update(changedCities, List.of(updated));
        changedCities.forEach(c -> cities.put(c.id(), c));
        warps.put(updated.id(), updated);
        publish();
        return Outcome.of(ResultCode.WARP_UPDATED, updated.name());
    }

    public synchronized @NotNull Outcome alias(@NotNull String warpName, @NotNull String alias, boolean add) throws SQLException {
        Optional<Warp> found = index.findWarp(warpName);
        if (found.isEmpty()) return Outcome.of(ResultCode.WARP_NOT_FOUND, warpName);
        Warp warp = found.get();

        List<String> aliases = new ArrayList<>(warp.aliases());
        if (add) {
            Outcome invalid = validateNewName(alias, null, null);
            if (invalid != null) return invalid;
            repository.addAlias(warp.id(), alias);
            aliases.add(alias);
        } else {
            String normalized = Names.normalize(alias);
            Optional<String> existing = aliases.stream().filter(a -> Names.normalize(a).equals(normalized)).findFirst();
            if (existing.isEmpty()) return Outcome.of(ResultCode.ALIAS_NOT_FOUND, alias, warp.name());
            repository.removeAlias(warp.id(), existing.get());
            aliases.remove(existing.get());
        }
        aliases.sort(String.CASE_INSENSITIVE_ORDER);
        warps.put(warp.id(), new Warp(warp.id(), warp.name(), warp.displayName(), aliases, warp.area(), warp.cityId(), warp.location(), warp.item()));
        publish();
        return Outcome.of(add ? ResultCode.ALIAS_ADDED : ResultCode.ALIAS_REMOVED, alias, warp.name());
    }

    // ---------------------------------------------------------------- cities

    public synchronized @NotNull Outcome createCity(@NotNull String name, @NotNull String areaCode, @NotNull String displayName) throws SQLException {
        Outcome invalid = validateNewName(name, null, null);
        if (invalid != null) return invalid;
        if (!Names.isValidDisplayName(displayName)) return Outcome.of(ResultCode.DISPLAY_NAME_INVALID, displayName);
        Area area = Area.fromCode(areaCode);
        if (area == null) return Outcome.of(ResultCode.INVALID_AREA, areaCode);

        City city = new City(0, name, displayName.trim(), area, null, null);
        int id = repository.insertCity(city);
        city = new City(id, city.name(), city.displayName(), area, null, null);
        cities.put(id, city);
        publish();
        return Outcome.of(ResultCode.CITY_CREATED, city.name());
    }

    public synchronized @NotNull Outcome deleteCity(@NotNull String name) throws SQLException {
        Optional<City> city = index.findCity(name);
        if (city.isEmpty()) return Outcome.of(ResultCode.CITY_NOT_FOUND, name);

        repository.deleteCity(city.get().id());
        cities.remove(city.get().id());
        warps.replaceAll((id, w) -> city.get().id() == (w.cityId() == null ? -1 : w.cityId())
                ? new Warp(w.id(), w.name(), w.displayName(), w.aliases(), w.area(), null, w.location(), w.item()) : w);
        publish();
        return Outcome.of(ResultCode.CITY_DELETED, city.get().name());
    }

    public synchronized @NotNull Outcome editCity(@NotNull String name, @NotNull CityField field, @NotNull String value) throws SQLException {
        Optional<City> found = index.findCity(name);
        if (found.isEmpty()) return Outcome.of(ResultCode.CITY_NOT_FOUND, name);
        City city = found.get();
        String trimmed = value.trim();

        City updated;
        List<Warp> changedWarps = new ArrayList<>();
        switch (field) {
            case NAME -> {
                Outcome invalid = validateNewName(trimmed, null, city.id());
                if (invalid != null) return invalid;
                updated = new City(city.id(), trimmed, city.displayName(), city.area(), city.mainWarpId(), city.item());
            }
            case DISPLAY_NAME -> {
                if (!Names.isValidDisplayName(trimmed)) return Outcome.of(ResultCode.DISPLAY_NAME_INVALID, trimmed);
                updated = new City(city.id(), city.name(), trimmed, city.area(), city.mainWarpId(), city.item());
            }
            case AREA -> {
                Area area = Area.fromCode(trimmed);
                if (area == null) return Outcome.of(ResultCode.INVALID_AREA, trimmed);
                updated = new City(city.id(), city.name(), city.displayName(), area, city.mainWarpId(), city.item());
                for (Warp w : warps.values()) {
                    if (w.cityId() != null && w.cityId() == city.id()) {
                        changedWarps.add(new Warp(w.id(), w.name(), w.displayName(), w.aliases(), area, w.cityId(), w.location(), w.item()));
                    }
                }
            }
            case MAIN_WARP -> {
                Integer mainWarpId = null;
                if (!trimmed.isEmpty()) {
                    Optional<Warp> warp = index.findWarp(trimmed);
                    if (warp.isEmpty()) return Outcome.of(ResultCode.WARP_NOT_FOUND, trimmed);
                    if (warp.get().cityId() == null || warp.get().cityId() != city.id()) {
                        return Outcome.of(ResultCode.WARP_NOT_IN_CITY, warp.get().name(), city.name());
                    }
                    mainWarpId = warp.get().id();
                }
                updated = withMainWarp(city, mainWarpId);
            }
            case ITEM -> {
                String item = parseItem(trimmed);
                if (item == null && !trimmed.isEmpty()) return Outcome.of(ResultCode.INVALID_VALUE, trimmed);
                updated = new City(city.id(), city.name(), city.displayName(), city.area(), city.mainWarpId(), item);
            }
            default -> throw new IllegalStateException("Unhandled field " + field);
        }

        repository.update(List.of(updated), changedWarps);
        cities.put(updated.id(), updated);
        changedWarps.forEach(w -> warps.put(w.id(), w));
        publish();
        return Outcome.of(ResultCode.CITY_UPDATED, updated.name());
    }

    // ---------------------------------------------------------------- helpers

    /**
     * @return an error outcome if the name can't be used for a new warp, alias or city, otherwise null
     */
    private @Nullable Outcome validateNewName(@NotNull String name, @Nullable Integer ignoreWarpId, @Nullable Integer ignoreCityId) {
        if (!Names.isValid(name)) return Outcome.of(ResultCode.NAME_INVALID, name);
        if (Names.isReserved(name)) return Outcome.of(ResultCode.NAME_RESERVED, name);
        if (index.isNameTaken(name, ignoreWarpId, ignoreCityId)) return Outcome.of(ResultCode.NAME_TAKEN, name);
        return null;
    }

    private @NotNull Optional<Warp> warpByExactName(@NotNull String name) {
        String normalized = Names.normalize(name);
        return warps.values().stream().filter(w -> Names.normalize(w.name()).equals(normalized)).findFirst();
    }

    private static boolean isMainWarp(@NotNull City city, @NotNull Warp warp) {
        return city.mainWarpId() != null && city.mainWarpId() == warp.id();
    }

    private static @NotNull City withMainWarp(@NotNull City city, @Nullable Integer mainWarpId) {
        return new City(city.id(), city.name(), city.displayName(), city.area(), mainWarpId, city.item());
    }

    private static @NotNull Warp withLocation(@NotNull Warp warp, @NotNull WarpLocation location) {
        return new Warp(warp.id(), warp.name(), warp.displayName(), warp.aliases(), warp.area(), warp.cityId(), location, warp.item());
    }

    /**
     * @return the item string if it is a material name or {@code head(<id>)}, null if empty or invalid
     */
    private static @Nullable String parseItem(@NotNull String value) {
        return !value.isEmpty() && ITEM_PATTERN.matcher(value).matches() ? value : null;
    }

    private void publish() {
        rebuild();
        onChange.accept(index.snapshot());
    }

    private void rebuild() {
        version++;
        index = new WarpIndex(new WarpSnapshot(version, new ArrayList<>(warps.values()), new ArrayList<>(cities.values())));
    }
}
