package com.alpsbte.visit.paper.messaging;

import com.alpsbte.visit.common.model.WarpLocation;
import com.alpsbte.visit.common.protocol.Frames;
import com.alpsbte.visit.common.protocol.PacketReader;
import com.alpsbte.visit.common.protocol.PacketWriter;
import com.alpsbte.visit.common.protocol.VisitChannel;
import com.alpsbte.visit.paper.AlpsVisit;
import com.alpsbte.visit.paper.lang.LangPaths;
import com.alpsbte.visit.paper.util.Chat;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Sends messages to the Alps-Visit proxy plugin and matches responses to their requests.
 * Plugin messages travel through a player's connection, so every message is sent on behalf of a player.
 */
public final class PaperMessenger {
    private static final long REQUEST_TIMEOUT_SECONDS = 10;

    private final AlpsVisit plugin;
    private final AtomicInteger requestIds = new AtomicInteger();
    private final Map<Integer, CompletableFuture<PacketReader.Response>> pending = new ConcurrentHashMap<>();

    public PaperMessenger(@NotNull AlpsVisit plugin) {
        this.plugin = plugin;
    }

    /**
     * Sends a message that expects no response.
     */
    public void send(@NotNull Player player, @NotNull String label, @NotNull Consumer<PacketWriter> body) {
        PacketWriter writer = PacketWriter.message(label, 0);
        body.accept(writer);
        sendFrames(player, writer);
    }

    /**
     * Sends a request. The returned future completes on the main thread, exceptionally with a
     * {@link TimeoutException} if the proxy doesn't answer in time.
     */
    public @NotNull CompletableFuture<PacketReader.Response> request(@NotNull Player player, @NotNull String label, @NotNull Consumer<PacketWriter> body) {
        int requestId = nextRequestId();
        PacketWriter writer = PacketWriter.message(label, requestId);
        body.accept(writer);

        CompletableFuture<PacketReader.Response> future = new CompletableFuture<>();
        pending.put(requestId, future);
        future.orTimeout(REQUEST_TIMEOUT_SECONDS, TimeUnit.SECONDS).whenComplete((r, e) -> pending.remove(requestId));
        sendFrames(player, writer);

        CompletableFuture<PacketReader.Response> onMainThread = new CompletableFuture<>();
        future.whenComplete((response, error) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (error != null) onMainThread.completeExceptionally(error);
            else onMainThread.complete(response);
        }));
        return onMainThread;
    }

    /**
     * Sends a request and handles its response on the main thread. Timeouts and errors are reported to the player.
     */
    public void request(@NotNull Player player, @NotNull String label, @NotNull Consumer<PacketWriter> body, @NotNull Consumer<PacketReader.Response> handler) {
        request(player, label, body).whenComplete((response, error) -> {
            if (!player.isOnline()) return;
            if (error != null) {
                if (!(unwrap(error) instanceof TimeoutException)) plugin.getComponentLogger().error("Request '{}' failed", label, error);
                Chat.alert(player, LangPaths.Message.REQUEST_TIMEOUT);
                return;
            }
            handler.accept(response);
        });
    }

    /**
     * Completes the request the response belongs to. Unknown ids (e.g. timed out requests) are ignored.
     */
    void complete(int requestId, @NotNull PacketReader.Response response) {
        CompletableFuture<PacketReader.Response> future = pending.remove(requestId);
        if (future != null) future.complete(response);
    }

    /**
     * Converts a Bukkit location to a {@link WarpLocation}. The server name is filled in by the proxy.
     */
    public static @NotNull WarpLocation toWarpLocation(@NotNull Location location) {
        return new WarpLocation("", location.getWorld().getName(), location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch());
    }

    private void sendFrames(Player player, PacketWriter writer) {
        for (byte[] frame : Frames.encode(writer.toByteArray())) {
            player.sendPluginMessage(plugin, VisitChannel.ID, frame);
        }
    }

    private int nextRequestId() {
        int id;
        do {
            id = requestIds.incrementAndGet();
        } while (id == 0);
        return id;
    }

    private static Throwable unwrap(Throwable error) {
        return error instanceof java.util.concurrent.CompletionException && error.getCause() != null ? error.getCause() : error;
    }
}
