package com.alpsbte.visit.common.model;

import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * A personal teleport point of a player.
 */
public record Home(@NotNull UUID owner, @NotNull String name, @NotNull WarpLocation location) {}
