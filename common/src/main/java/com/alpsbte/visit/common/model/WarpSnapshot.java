package com.alpsbte.visit.common.model;

import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * The complete set of warps and cities, distributed by the proxy to every server.
 *
 * @param version changes whenever the data changes, so servers can tell whether their copy is outdated
 */
public record WarpSnapshot(long version, @NotNull List<Warp> warps, @NotNull List<City> cities) {
    public static final WarpSnapshot EMPTY = new WarpSnapshot(0, List.of(), List.of());

    public WarpSnapshot {
        warps = List.copyOf(warps);
        cities = List.copyOf(cities);
    }
}
