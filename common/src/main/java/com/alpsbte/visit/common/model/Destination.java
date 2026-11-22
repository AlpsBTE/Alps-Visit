package com.alpsbte.visit.common.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Something listed in the warp menus: either a {@link Warp} or a {@link City}.
 */
public sealed interface Destination permits Warp, City {
    int id();

    @NotNull String name();

    @NotNull String displayName();

    @NotNull Area area();

    @Nullable String item();
}
