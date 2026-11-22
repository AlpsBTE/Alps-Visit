package com.alpsbte.visit.common.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A city groups multiple warps. It appears in the warp list of its region and opens its own menu.
 *
 * @param id          database id
 * @param name        unique, case-insensitive identifier used in commands (shares its namespace with warp names and aliases)
 * @param displayName name shown to players
 * @param area        country and region of the city, all of its warps share it
 * @param mainWarpId  the warp leading to the most significant built part of the city, or null
 * @param item        optional item override ({@code MATERIAL} or {@code head(<id>)}), null for the default city item
 */
public record City(int id,
                   @NotNull String name,
                   @NotNull String displayName,
                   @NotNull Area area,
                   @Nullable Integer mainWarpId,
                   @Nullable String item) implements Destination {
    public @NotNull Country country() {
        return area.country();
    }

    public @Nullable Region region() {
        return area.region();
    }
}
