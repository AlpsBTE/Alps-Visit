package com.alpsbte.visit.paper.data;

import com.alpsbte.visit.paper.config.ConfigUtil;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks actions that have to be repeated to be confirmed, such as overwriting a home or deleting a warp.
 */
public final class Confirmations {
    private record Pending(String action, long expiresAt) {}

    private final Map<UUID, Pending> pending = new ConcurrentHashMap<>();

    /**
     * @return true if the player requested the same action within the confirmation window (and consumes it)
     */
    public boolean isConfirmed(@NotNull UUID player, @NotNull String action) {
        Pending entry = pending.get(player);
        if (entry == null || !entry.action().equals(action) || System.currentTimeMillis() > entry.expiresAt()) return false;
        pending.remove(player);
        return true;
    }

    /**
     * Remembers the action, so repeating it within the window confirms it.
     */
    public void arm(@NotNull UUID player, @NotNull String action) {
        pending.put(player, new Pending(action, System.currentTimeMillis() + seconds() * 1000L));
    }

    public void clear(@NotNull UUID player) {
        pending.remove(player);
    }

    public int seconds() {
        return ConfigUtil.main().confirmSeconds();
    }
}
