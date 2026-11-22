package com.alpsbte.visit.common.model;

import com.alpsbte.visit.common.util.Names;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * The countries Alps BTE is responsible for.
 * Display names are not stored here, they are translated via the {@link #langKey() language key}.
 */
public enum Country {
    AT(true),
    CH(true),
    LI(false);

    private final boolean hasRegions;

    Country(boolean hasRegions) {
        this.hasRegions = hasRegions;
    }

    /**
     * @return whether warps of this country are further subdivided into {@link Region regions} (states / cantons)
     */
    public boolean hasRegions() {
        return hasRegions;
    }

    /**
     * @return all regions belonging to this country, empty if the country has no subdivision
     */
    public @NotNull List<Region> regions() {
        return Arrays.stream(Region.values()).filter(r -> r.country() == this).toList();
    }

    public @NotNull String code() {
        return name();
    }

    public @NotNull String langKey() {
        return "country." + name().toLowerCase(Locale.ROOT);
    }

    public static @Nullable Country parse(@Nullable String input) {
        if (input == null) return null;
        String normalized = Names.normalize(input);
        for (Country country : values()) {
            if (country.name().toLowerCase(Locale.ROOT).equals(normalized)) return country;
        }
        return null;
    }
}
