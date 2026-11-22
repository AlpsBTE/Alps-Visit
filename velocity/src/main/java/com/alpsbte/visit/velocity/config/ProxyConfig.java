package com.alpsbte.visit.velocity.config;

import com.alpsbte.alpslib.io.database.DatabaseSection;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.objectmapping.meta.Comment;
import org.spongepowered.configurate.objectmapping.meta.Setting;

@ConfigSerializable
public class ProxyConfig {
    @Comment("MariaDB connection. Warps, cities and homes are stored here.")
    @Setting("database")
    private DatabaseSection database;

    @Setting("teleport")
    private TeleportSection teleport = new TeleportSection(30);

    @SuppressWarnings("unused")
    @Comment("NOTE: Do not change!")
    @Setting("version")
    private String version;

    public DatabaseSection database() {
        return database;
    }

    public TeleportSection teleport() {
        return teleport;
    }

    @ConfigSerializable
    public record TeleportSection(
            @Comment("How long a teleport to another server waits for the player to arrive there")
            @Setting("pending-timeout-seconds") int pendingTimeoutSeconds) {}
}
