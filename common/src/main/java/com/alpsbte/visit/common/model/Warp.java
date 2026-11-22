package com.alpsbte.visit.common.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A warp to a real-world location.
 *
 * @param id          database id
 * @param name        unique, case-insensitive identifier used in commands (e.g. {@code Vienna})
 * @param displayName name shown to players (e.g. {@code Wien – Stephansplatz})
 * @param aliases     additional identifiers that resolve to this warp
 * @param area        country and region of the warp
 * @param cityId      id of the city this warp belongs to, or null
 * @param location    target location
 * @param item        optional item override ({@code MATERIAL} or {@code head(<id>)}), null for the default warp item
 */
public record Warp(int id,
                   @NotNull String name,
                   @NotNull String displayName,
                   @NotNull List<String> aliases,
                   @NotNull Area area,
                   @Nullable Integer cityId,
                   @NotNull WarpLocation location,
                   @Nullable String item) implements Destination {
    public Warp {
        aliases = List.copyOf(aliases);
    }

    public @NotNull Country country() {
        return area.country();
    }

    public @Nullable Region region() {
        return area.region();
    }
}
