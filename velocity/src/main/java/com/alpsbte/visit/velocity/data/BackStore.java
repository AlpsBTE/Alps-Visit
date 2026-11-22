package com.alpsbte.visit.velocity.data;

import com.alpsbte.visit.common.model.WarpLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The location each online player was at before their last teleport, used by /back.
 */
public final class BackStore {
    private final Map<UUID, WarpLocation> locations = new ConcurrentHashMap<>();

    public void set(@NotNull UUID player, @NotNull WarpLocation location) {
        locations.put(player, location);
    }

    public @Nullable WarpLocation get(@NotNull UUID player) {
        return locations.get(player);
    }

    public void remove(@NotNull UUID player) {
        locations.remove(player);
    }
}
