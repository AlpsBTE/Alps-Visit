package com.alpsbte.visit.velocity.handler;

import com.alpsbte.visit.common.model.WarpIndex;
import com.alpsbte.visit.velocity.data.BackStore;
import com.alpsbte.visit.velocity.data.HomeStore;
import com.alpsbte.visit.velocity.data.WarpStore;
import com.alpsbte.visit.velocity.messaging.RequestContext;
import com.alpsbte.visit.velocity.teleport.TeleportService;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Keeps servers in sync when players join them and cleans up when players leave the network.
 */
public final class SessionHandler {
    private final WarpStore warpStore;
    private final HomeStore homeStore;
    private final BackStore backStore;
    private final TeleportService teleportService;

    public SessionHandler(@NotNull WarpStore warpStore, @NotNull HomeStore homeStore, @NotNull BackStore backStore, @NotNull TeleportService teleportService) {
        this.warpStore = warpStore;
        this.homeStore = homeStore;
        this.backStore = backStore;
        this.teleportService = teleportService;
    }

    /**
     * A player joined a server. Sends the snapshot if the server's copy is outdated (it may have been empty while
     * warps changed, or it restarted) and delivers a pending cross-server teleport.
     */
    public void playerReady(@NotNull RequestContext context) {
        long knownVersion = context.in().readLong();
        WarpIndex index = warpStore.index();
        if (knownVersion != index.version()) context.messenger().sendSnapshot(context.connection(), index.snapshot());
        teleportService.onPlayerReady(context.player(), context.connection());
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        homeStore.evict(uuid);
        backStore.remove(uuid);
        teleportService.forget(uuid);
    }
}
