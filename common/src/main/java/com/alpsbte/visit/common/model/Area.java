package com.alpsbte.visit.common.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * A country, optionally narrowed down to a region. Countries with regions (AT, CH) always require one.
 *
 * @param country the country
 * @param region  the region, null if the country has no regions
 */
public record Area(@NotNull Country country, @Nullable Region region) {
    public Area {
        Objects.requireNonNull(country, "country");
        if (region != null && region.country() != country) {
            throw new IllegalArgumentException("Region " + region.iso() + " does not belong to " + country);
        }
        if (country.hasRegions() && region == null) {
            throw new IllegalArgumentException("Country " + country + " requires a region");
        }
        if (!country.hasRegions() && region != null) {
            throw new IllegalArgumentException("Country " + country + " has no regions");
        }
    }

    public static @NotNull Area of(@NotNull Region region) {
        return new Area(region.country(), region);
    }

    /**
     * @return the wire representation: the region's ISO code, or the country code if there is no region
     */
    public @NotNull String code() {
        return region != null ? region.iso() : country.code();
    }

    /**
     * Parses the wire representation produced by {@link #code()}.
     *
     * @return the area or null if the code is invalid
     */
    public static @Nullable Area fromCode(@Nullable String code) {
        if (code == null) return null;
        Region region = Region.fromIso(code);
        if (region != null) return of(region);
        Country country = Country.parse(code);
        if (country != null && !country.hasRegions()) return new Area(country, null);
        return null;
    }
}
