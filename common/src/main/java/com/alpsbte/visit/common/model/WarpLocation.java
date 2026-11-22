package com.alpsbte.visit.common.model;

import org.jetbrains.annotations.NotNull;

/**
 * A location on a specific server of the network.
 */
public record WarpLocation(@NotNull String server, @NotNull String world, double x, double y, double z, float yaw, float pitch) {
    /**
     * @return a copy of this location on the given server
     */
    public @NotNull WarpLocation withServer(@NotNull String server) {
        return new WarpLocation(server, world, x, y, z, yaw, pitch);
    }
}
