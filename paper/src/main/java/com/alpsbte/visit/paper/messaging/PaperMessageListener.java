package com.alpsbte.visit.paper.messaging;

import com.alpsbte.visit.common.model.WarpLocation;
import com.alpsbte.visit.common.protocol.Frames;
import com.alpsbte.visit.common.protocol.Labels;
import com.alpsbte.visit.common.protocol.PacketReader;
import com.alpsbte.visit.common.protocol.TeleportKind;
import com.alpsbte.visit.common.protocol.VisitChannel;
import com.alpsbte.visit.paper.AlpsVisit;
import com.alpsbte.visit.paper.data.WarpCache;
import com.alpsbte.visit.paper.teleport.ArrivalHandler;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Receives messages from the Alps-Visit proxy plugin. The proxy never forwards this channel from clients,
 * so every message on it comes from the proxy. Runs on the main thread.
 */
public final class PaperMessageListener implements PluginMessageListener {
    private final AlpsVisit plugin;
    private final PaperMessenger messenger;
    private final WarpCache warpCache;
    private final ArrivalHandler arrivalHandler;
    private final Frames.Reassembler reassembler = new Frames.Reassembler();

    public PaperMessageListener(@NotNull AlpsVisit plugin, @NotNull PaperMessenger messenger, @NotNull WarpCache warpCache, @NotNull ArrivalHandler arrivalHandler) {
        this.plugin = plugin;
        this.messenger = messenger;
        this.warpCache = warpCache;
        this.arrivalHandler = arrivalHandler;
    }

    @Override
    public void onPluginMessageReceived(@NotNull String channel, @NotNull Player player, byte @NotNull [] frame) {
        if (!channel.equals(VisitChannel.ID)) return;
        try {
            byte[] message = reassembler.accept(frame);
            if (message != null) handle(new PacketReader(message));
        } catch (RuntimeException e) {
            plugin.getComponentLogger().warn("Dropping malformed message from the proxy", e);
        }
    }

    private void handle(PacketReader in) {
        switch (in.label()) {
            case Labels.RESPONSE -> messenger.complete(in.requestId(), in.readResponse());
            case Labels.SNAPSHOT -> warpCache.update(in.readSnapshot());
            case Labels.TELEPORT -> {
                UUID playerId = in.readUuid();
                TeleportKind kind = TeleportKind.valueOf(in.readString());
                String reference = in.readString();
                WarpLocation location = in.readLocation();
                arrivalHandler.teleport(playerId, kind, reference, location);
            }
            default -> plugin.getComponentLogger().warn("Unknown message '{}' from the proxy", in.label());
        }
    }
}
