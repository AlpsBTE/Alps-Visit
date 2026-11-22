package com.alpsbte.visit.paper.listener;

import com.alpsbte.visit.common.protocol.Labels;
import com.alpsbte.visit.paper.AlpsVisit;
import com.alpsbte.visit.paper.data.Confirmations;
import com.alpsbte.visit.paper.data.HomeCache;
import com.alpsbte.visit.paper.data.WarpCache;
import com.alpsbte.visit.paper.messaging.PaperMessenger;
import com.alpsbte.visit.paper.service.HomeService;
import com.alpsbte.visit.paper.teleport.ArrivalHandler;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

/**
 * Announces joining players to the proxy and reports teleports by other plugins for /back.
 */
public final class PlayerListener implements Listener {
    /** Teleports by other plugins or commands that should be undoable with /back. */
    private static final Set<PlayerTeleportEvent.TeleportCause> BACK_CAUSES = Set.of(
            PlayerTeleportEvent.TeleportCause.COMMAND, PlayerTeleportEvent.TeleportCause.PLUGIN);
    /** Teleports shorter than this (within the same world) are not worth returning to. */
    private static final double MIN_BACK_DISTANCE_SQUARED = 10 * 10;
    /** Wait until the client has registered the plugin channel before sending. */
    private static final long READY_DELAY_TICKS = 2;

    private final AlpsVisit plugin;
    private final PaperMessenger messenger;
    private final WarpCache warpCache;
    private final HomeCache homeCache;
    private final HomeService homeService;
    private final Confirmations confirmations;
    private final ArrivalHandler arrivalHandler;

    public PlayerListener(@NotNull AlpsVisit plugin, @NotNull PaperMessenger messenger, @NotNull WarpCache warpCache, @NotNull HomeCache homeCache,
                          @NotNull HomeService homeService, @NotNull Confirmations confirmations, @NotNull ArrivalHandler arrivalHandler) {
        this.plugin = plugin;
        this.messenger = messenger;
        this.warpCache = warpCache;
        this.homeCache = homeCache;
        this.homeService = homeService;
        this.confirmations = confirmations;
        this.arrivalHandler = arrivalHandler;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            messenger.send(player, Labels.PLAYER_READY, out -> out.writeLong(warpCache.version()));
            homeService.refreshCache(player);
        }, READY_DELAY_TICKS);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        homeCache.clear(event.getPlayer().getUniqueId());
        confirmations.clear(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (!BACK_CAUSES.contains(event.getCause())) return;
        Player player = event.getPlayer();
        if (arrivalHandler.isTeleporting(player.getUniqueId()) || !player.hasPermission("alpsbte.back")) return;

        Location from = event.getFrom();
        Location to = event.getTo();
        if (from.getWorld().equals(to.getWorld()) && from.distanceSquared(to) < MIN_BACK_DISTANCE_SQUARED) return;
        messenger.send(player, Labels.BACK_UPDATE, out -> out.writeLocation(PaperMessenger.toWarpLocation(from)));
    }
}
