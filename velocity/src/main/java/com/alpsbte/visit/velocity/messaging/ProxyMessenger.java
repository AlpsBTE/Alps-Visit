package com.alpsbte.visit.velocity.messaging;

import com.alpsbte.visit.common.model.WarpLocation;
import com.alpsbte.visit.common.model.WarpSnapshot;
import com.alpsbte.visit.common.protocol.Frames;
import com.alpsbte.visit.common.protocol.Labels;
import com.alpsbte.visit.common.protocol.PacketWriter;
import com.alpsbte.visit.common.protocol.TeleportKind;
import com.alpsbte.visit.common.protocol.VisitChannel;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import org.jetbrains.annotations.NotNull;

/**
 * Sends messages to the Alps-Visit plugins on the backend servers.
 */
public final class ProxyMessenger {
    public static final MinecraftChannelIdentifier CHANNEL = MinecraftChannelIdentifier.create(VisitChannel.NAMESPACE, VisitChannel.NAME);

    private final ProxyServer proxy;

    public ProxyMessenger(@NotNull ProxyServer proxy) {
        this.proxy = proxy;
    }

    /**
     * Sends a message to the server the given connection belongs to, through that connection.
     */
    public void send(@NotNull ServerConnection connection, @NotNull PacketWriter message) {
        for (byte[] frame : Frames.encode(message.toByteArray())) {
            connection.sendPluginMessage(CHANNEL, frame);
        }
    }

    /**
     * Sends a message to every server that currently has players (plugin messages need a player connection).
     * Servers without players catch up when the next player joins (see {@link Labels#PLAYER_READY}).
     */
    public void broadcast(@NotNull PacketWriter message) {
        var frames = Frames.encode(message.toByteArray());
        for (RegisteredServer server : proxy.getAllServers()) {
            if (server.getPlayersConnected().isEmpty()) continue;
            for (byte[] frame : frames) server.sendPluginMessage(CHANNEL, frame);
        }
    }

    public void sendSnapshot(@NotNull ServerConnection connection, @NotNull WarpSnapshot snapshot) {
        send(connection, PacketWriter.message(Labels.SNAPSHOT, 0).writeSnapshot(snapshot));
    }

    public void broadcastSnapshot(@NotNull WarpSnapshot snapshot) {
        broadcast(PacketWriter.message(Labels.SNAPSHOT, 0).writeSnapshot(snapshot));
    }

    public void sendTeleport(@NotNull ServerConnection connection, @NotNull Player player, @NotNull TeleportKind kind,
                             @NotNull String reference, @NotNull WarpLocation location) {
        send(connection, PacketWriter.message(Labels.TELEPORT, 0)
                .writeUuid(player.getUniqueId())
                .writeString(kind.name())
                .writeString(reference)
                .writeLocation(location));
    }
}
