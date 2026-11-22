package com.alpsbte.visit.velocity.messaging;

import com.alpsbte.visit.common.model.WarpLocation;
import com.alpsbte.visit.common.protocol.PacketReader;
import com.alpsbte.visit.common.protocol.PacketWriter;
import com.alpsbte.visit.common.protocol.ResultCode;
import com.alpsbte.visit.velocity.data.Outcome;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ServerConnection;
import org.jetbrains.annotations.NotNull;

/**
 * A message received from a backend server on behalf of a player.
 *
 * @param player     the player whose connection carried the message
 * @param connection the player's connection to the sending server
 * @param in         the message, positioned after label and request id
 */
public record RequestContext(@NotNull Player player, @NotNull ServerConnection connection, @NotNull PacketReader in, @NotNull ProxyMessenger messenger) {
    public @NotNull String serverName() {
        return connection.getServerInfo().getName();
    }

    /**
     * Reads a location sent by the server. Servers don't know their own name in the network, so it is filled in here.
     */
    public @NotNull WarpLocation readLocation() {
        return in.readLocation().withServer(serverName());
    }

    public void reply(@NotNull Outcome outcome) {
        reply(outcome.code(), outcome.args());
    }

    public void reply(@NotNull ResultCode code, @NotNull String... args) {
        if (in.requestId() == 0) return;
        messenger.send(connection, PacketWriter.response(in.requestId(), code, args));
    }

    /**
     * Sends a response with additional payload. The writer must have been created by {@link #response(ResultCode, String...)}.
     */
    public void reply(@NotNull PacketWriter response) {
        if (in.requestId() == 0) return;
        messenger.send(connection, response);
    }

    public @NotNull PacketWriter response(@NotNull ResultCode code, @NotNull String... args) {
        return PacketWriter.response(in.requestId(), code, args);
    }
}
