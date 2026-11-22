package com.alpsbte.visit.common.model;

import com.alpsbte.visit.common.util.Names;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Immutable lookup structure over a {@link WarpSnapshot}.
 * <p>
 * Warp names, warp aliases and city names share one case- and accent-insensitive namespace,
 * so a single query always resolves unambiguously.
 */
public final class WarpIndex {
    /** Sorts destinations alphabetically by their display name, ignoring case and accents. */
    public static final Comparator<Destination> BY_DISPLAY_NAME =
            Comparator.comparing((Destination d) -> Names.normalize(d.displayName())).thenComparing(Destination::name);

    private final WarpSnapshot snapshot;
    private final Map<Integer, Warp> warpsById = new HashMap<>();
    private final Map<Integer, City> citiesById = new HashMap<>();
    /** normalized warp name or alias -> warp */
    private final Map<String, Warp> warpsByName = new HashMap<>();
    /** normalized city name -> city */
    private final Map<String, City> citiesByName = new HashMap<>();
    private final Map<Integer, List<Warp>> warpsByCity = new HashMap<>();

    public WarpIndex(@NotNull WarpSnapshot snapshot) {
        this.snapshot = snapshot;
        for (City city : snapshot.cities()) {
            citiesById.put(city.id(), city);
            citiesByName.put(Names.normalize(city.name()), city);
        }
        for (Warp warp : snapshot.warps()) {
            warpsById.put(warp.id(), warp);
            warpsByName.put(Names.normalize(warp.name()), warp);
            for (String alias : warp.aliases()) warpsByName.putIfAbsent(Names.normalize(alias), warp);
            if (warp.cityId() != null && citiesById.containsKey(warp.cityId())) {
                warpsByCity.computeIfAbsent(warp.cityId(), id -> new ArrayList<>()).add(warp);
            }
        }
        warpsByCity.values().forEach(list -> list.sort(BY_DISPLAY_NAME));
    }

    public @NotNull WarpSnapshot snapshot() {
        return snapshot;
    }

    public long version() {
        return snapshot.version();
    }

    public boolean isEmpty() {
        return snapshot.warps().isEmpty();
    }

    public @NotNull List<Warp> warps() {
        return snapshot.warps();
    }

    public @NotNull List<City> cities() {
        return snapshot.cities();
    }

    public @NotNull Optional<Warp> warp(int id) {
        return Optional.ofNullable(warpsById.get(id));
    }

    public @NotNull Optional<City> city(int id) {
        return Optional.ofNullable(citiesById.get(id));
    }

    /**
     * Finds a warp by its name or one of its aliases.
     */
    public @NotNull Optional<Warp> findWarp(@NotNull String nameOrAlias) {
        return Optional.ofNullable(warpsByName.get(Names.normalize(nameOrAlias)));
    }

    public @NotNull Optional<City> findCity(@NotNull String name) {
        return Optional.ofNullable(citiesByName.get(Names.normalize(name)));
    }

    /**
     * Checks whether a name is already used by a warp, alias or city.
     *
     * @param name          the name to check
     * @param ignoreWarpId  a warp whose name and aliases should be ignored (when renaming), or null
     * @param ignoreCityId  a city whose name should be ignored (when renaming), or null
     */
    public boolean isNameTaken(@NotNull String name, @Nullable Integer ignoreWarpId, @Nullable Integer ignoreCityId) {
        String normalized = Names.normalize(name);
        Warp warp = warpsByName.get(normalized);
        if (warp != null && (ignoreWarpId == null || warp.id() != ignoreWarpId)) return true;
        City city = citiesByName.get(normalized);
        return city != null && (ignoreCityId == null || city.id() != ignoreCityId);
    }

    /**
     * @return all warps of the city, sorted by display name, with the city's main warp first
     */
    public @NotNull List<Warp> warpsOfCity(@NotNull City city) {
        List<Warp> warps = new ArrayList<>(warpsByCity.getOrDefault(city.id(), List.of()));
        if (city.mainWarpId() != null) {
            warps.stream().filter(w -> w.id() == city.mainWarpId()).findFirst().ifPresent(main -> {
                warps.remove(main);
                warps.addFirst(main);
            });
        }
        return warps;
    }

    public @NotNull Optional<Warp> mainWarp(@NotNull City city) {
        if (city.mainWarpId() == null) return Optional.empty();
        return warp(city.mainWarpId()).filter(w -> city.id() == (w.cityId() == null ? -1 : w.cityId()));
    }

    /**
     * Lists what a player sees after selecting a region (or a country without regions):
     * first all cities of the area, then all warps that are not part of a city, each group sorted by display name.
     */
    public @NotNull List<Destination> destinations(@NotNull Area area) {
        List<Destination> cities = new ArrayList<>();
        List<Destination> warps = new ArrayList<>();
        for (City city : snapshot.cities()) {
            if (city.area().equals(area)) cities.add(city);
        }
        for (Warp warp : snapshot.warps()) {
            if (warp.area().equals(area) && !isInCity(warp)) warps.add(warp);
        }
        cities.sort(BY_DISPLAY_NAME);
        warps.sort(BY_DISPLAY_NAME);
        cities.addAll(warps);
        return cities;
    }

    /**
     * @return all warps of the area, including the ones in cities
     */
    public @NotNull List<Warp> warpsIn(@NotNull Area area) {
        return snapshot.warps().stream().filter(w -> w.area().equals(area)).toList();
    }

    /**
     * @return all warps of the country, including the ones in cities
     */
    public @NotNull List<Warp> warpsIn(@NotNull Country country) {
        return snapshot.warps().stream().filter(w -> w.country() == country).toList();
    }

    /**
     * @return the warps behind the given destinations: warps as they are, cities with all their warps; no duplicates
     */
    public @NotNull List<Warp> warpsOf(@NotNull List<? extends Destination> destinations) {
        Map<Integer, Warp> warps = new LinkedHashMap<>();
        for (Destination destination : destinations) {
            switch (destination) {
                case Warp warp -> warps.putIfAbsent(warp.id(), warp);
                case City city -> warpsOfCity(city).forEach(warp -> warps.putIfAbsent(warp.id(), warp));
            }
        }
        return List.copyOf(warps.values());
    }

    public int warpCount(@NotNull Area area) {
        return warpsIn(area).size();
    }

    public int warpCount(@NotNull Country country) {
        return warpsIn(country).size();
    }

    /**
     * Resolves a /warp query. Order: exact warp name or alias, exact city name, then a search.
     */
    public @NotNull Resolution resolve(@NotNull String query) {
        Optional<Warp> warp = findWarp(query);
        if (warp.isPresent()) return new Resolution.WarpMatch(warp.get());
        Optional<City> city = findCity(query);
        if (city.isPresent()) return new Resolution.CityMatch(city.get());
        List<Destination> results = search(query);
        return results.isEmpty() ? new Resolution.NoMatch(query) : new Resolution.SearchResults(query, results);
    }

    /**
     * Searches warps and cities whose name, display name or alias starts with or contains the query.
     * Prefix matches come first, then the rest; each group is sorted by display name.
     * Warps of a matching city are not listed separately, the city represents them.
     */
    public @NotNull List<Destination> search(@NotNull String query) {
        String normalized = Names.normalize(query);
        if (normalized.isEmpty()) return List.of();

        Map<Destination, Integer> ranks = new LinkedHashMap<>();
        for (City city : snapshot.cities()) {
            int rank = rank(normalized, city.name(), city.displayName(), List.of());
            if (rank >= 0) ranks.put(city, rank);
        }
        for (Warp warp : snapshot.warps()) {
            int rank = rank(normalized, warp.name(), warp.displayName(), warp.aliases());
            if (rank < 0) continue;
            City city = warp.cityId() == null ? null : citiesById.get(warp.cityId());
            if (city != null && ranks.containsKey(city)) continue;
            ranks.put(warp, rank);
        }
        return ranks.entrySet().stream()
                .sorted(Map.Entry.<Destination, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey(BY_DISPLAY_NAME)))
                .map(Map.Entry::getKey)
                .toList();
    }

    /**
     * @return names offered in tab completion: first all city names, then all warp names, each group sorted
     */
    public @NotNull List<String> completionNames() {
        Comparator<String> order = Comparator.comparing(Names::normalize).thenComparing(Comparator.naturalOrder());
        List<String> names = new ArrayList<>(snapshot.warps().size() + snapshot.cities().size());
        snapshot.cities().stream().map(City::name).sorted(order).forEach(names::add);
        snapshot.warps().stream().map(Warp::name).sorted(order).forEach(names::add);
        return names;
    }

    private boolean isInCity(Warp warp) {
        return warp.cityId() != null && citiesById.containsKey(warp.cityId());
    }

    /**
     * @return 0 for a prefix match, 1 for a contains match, -1 for no match
     */
    private static int rank(String query, String name, String displayName, List<String> aliases) {
        int best = -1;
        for (String candidate : concat(name, displayName, aliases)) {
            String normalized = Names.normalize(candidate);
            if (normalized.startsWith(query)) return 0;
            if (normalized.contains(query)) best = 1;
        }
        return best;
    }

    private static List<String> concat(String name, String displayName, List<String> aliases) {
        List<String> all = new ArrayList<>(aliases.size() + 2);
        all.add(name);
        all.add(displayName);
        all.addAll(aliases);
        return all;
    }

    /**
     * Result of {@link #resolve(String)}.
     */
    public sealed interface Resolution {
        record WarpMatch(@NotNull Warp warp) implements Resolution {}

        record CityMatch(@NotNull City city) implements Resolution {}

        record SearchResults(@NotNull String query, @NotNull List<Destination> results) implements Resolution {}

        record NoMatch(@NotNull String query) implements Resolution {}
    }
}
