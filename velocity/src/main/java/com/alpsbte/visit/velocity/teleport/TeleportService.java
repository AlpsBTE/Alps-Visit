package com.alpsbte.visit.velocity.teleport;

import com.alpsbte.visit.common.model.WarpLocation;
import com.alpsbte.visit.common.protocol.ResultCode;
import com.alpsbte.visit.common.protocol.TeleportKind;
import com.alpsbte.visit.velocity.data.BackStore;
import com.alpsbte.visit.velocity.messaging.ProxyMessenger;
import com.alpsbte.visit.velocity.messaging.RequestContext;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Teleports players to locations anywhere in the network.
 * <p>
 * If the target is on another server, the player is connected there first. The teleport is delivered once the
 * target server reports the player as ready ({@link com.alpsbte.visit.common.protocol.Labels#PLAYER_READY}).
 */
public final class TeleportService {
    private record Pending(@NotNull String server, @NotNull TeleportKind kind, @NotNull String reference,
                           @NotNull WarpLocation location, long expiresAt) {}

    private final ProxyServer proxy;
    private final Logger logger;
    private final ProxyMessenger messenger;
    private final BackStore backStore;
    private final Duration pendingTimeout;
    private final Map<UUID, Pending> pending = new ConcurrentHashMap<>();

    public TeleportService(@NotNull ProxyServer proxy, @NotNull Logger logger, @NotNull ProxyMessenger messenger,
                           @NotNull BackStore backStore, @NotNull Duration pendingTimeout) {
        this.proxy = proxy;
        this.logger = logger;
        this.messenger = messenger;
        this.backStore = backStore;
        this.pendingTimeout = pendingTimeout;
    }

    /**
     * Teleports the requesting player and replies to the request.
     *
     * @param from      where the player currently is; stored as their /back location once the teleport succeeds
     * @param target    where to teleport to
     * @param reference warp display name or home name, shown to the player on arrival
     */
    public void teleport(@NotNull RequestContext context, @NotNull WarpLocation from, @NotNull WarpLocation target,
                         @NotNull TeleportKind kind, @NotNull String reference) {
        Player player = context.player();

        if (target.server().equals(context.serverName())) {
            backStore.set(player.getUniqueId(), from);
            messenger.sendTeleport(context.connection(), player, kind, reference, target);
            context.reply(ResultCode.TELEPORTING);
            return;
        }

        Optional<RegisteredServer> server = proxy.getServer(target.server());
        if (server.isEmpty()) {
            logger.warn("Cannot teleport {} to unknown server '{}'", player.getUsername(), target.server());
            context.reply(ResultCode.SERVER_UNAVAILABLE, target.server());
            return;
        }

        pending.put(player.getUniqueId(), new Pending(target.server(), kind, reference, target, System.currentTimeMillis() + pendingTimeout.toMillis()));
        player.createConnectionRequest(server.get()).connect().whenComplete((result, error) -> {
            if (error == null && result.isSuccessful()) {
                backStore.set(player.getUniqueId(), from);
                return;
            }
            pending.remove(player.getUniqueId());
            if (error != null) logger.warn("Failed to connect {} to {}", player.getUsername(), target.server(), error);
            context.reply(ResultCode.SERVER_UNAVAILABLE, target.server());
        });
    }

    /**
     * Delivers a pending teleport, if any, once the player is ready on the target server.
     */
    public void onPlayerReady(@NotNull Player player, @NotNull ServerConnection connection) {
        Pending teleport = pending.get(player.getUniqueId());
        if (teleport == null || !teleport.server().equals(connection.getServerInfo().getName())) return;
        pending.remove(player.getUniqueId());
        if (System.currentTimeMillis() > teleport.expiresAt()) return;
        messenger.sendTeleport(connection, player, teleport.kind(), teleport.reference(), teleport.location());
    }

    public void forget(@NotNull UUID player) {
        pending.remove(player);
    }
}
