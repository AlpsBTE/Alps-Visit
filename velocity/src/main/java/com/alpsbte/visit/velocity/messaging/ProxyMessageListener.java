package com.alpsbte.visit.velocity.messaging;

import com.alpsbte.visit.common.protocol.Frames;
import com.alpsbte.visit.common.protocol.PacketReader;
import com.alpsbte.visit.common.protocol.ResultCode;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PluginMessageEvent;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.ServerConnection;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Receives messages from the backend servers and dispatches them to the registered handlers.
 * <p>
 * The channel is never forwarded: neither may a client inject messages that a server would trust,
 * nor should server messages reach the client.
 */
public final class ProxyMessageListener {
    @FunctionalInterface
    public interface Handler {
        void handle(@NotNull RequestContext context) throws Exception;
    }

    private final Object plugin;
    private final ProxyServer proxy;
    private final Logger logger;
    private final ProxyMessenger messenger;
    private final Map<String, Handler> handlers = new HashMap<>();
    private final Map<String, Frames.Reassembler> reassemblers = new ConcurrentHashMap<>();

    public ProxyMessageListener(@NotNull Object plugin, @NotNull ProxyServer proxy, @NotNull Logger logger, @NotNull ProxyMessenger messenger) {
        this.plugin = plugin;
        this.proxy = proxy;
        this.logger = logger;
        this.messenger = messenger;
    }

    public @NotNull ProxyMessageListener register(@NotNull String label, @NotNull Handler handler) {
        handlers.put(label, handler);
        return this;
    }

    @Subscribe
    public void onPluginMessage(PluginMessageEvent event) {
        if (!event.getIdentifier().equals(ProxyMessenger.CHANNEL)) return;
        event.setResult(PluginMessageEvent.ForwardResult.handled());
        if (!(event.getSource() instanceof ServerConnection connection)) return;

        byte[] message;
        try {
            message = reassemblers.computeIfAbsent(connection.getServerInfo().getName(), k -> new Frames.Reassembler()).accept(event.getData());
        } catch (IllegalArgumentException e) {
            logger.warn("Dropping malformed message from {}: {}", connection.getServerInfo().getName(), e.getMessage());
            return;
        }
        if (message == null) return;

        // Handlers may access the database, so they never run on the network thread
        proxy.getScheduler().buildTask(plugin, () -> dispatch(connection, message)).schedule();
    }

    private void dispatch(ServerConnection connection, byte[] message) {
        RequestContext context;
        try {
            context = new RequestContext(connection.getPlayer(), connection, new PacketReader(message), messenger);
        } catch (RuntimeException e) {
            logger.warn("Dropping unreadable message from {}", connection.getServerInfo().getName(), e);
            return;
        }

        Handler handler = handlers.get(context.in().label());
        if (handler == null) {
            logger.warn("No handler for message '{}' from {}", context.in().label(), context.serverName());
            return;
        }
        try {
            handler.handle(context);
        } catch (Exception e) {
            logger.error("Failed to handle '{}' for {} from {}", context.in().label(), context.player().getUsername(), context.serverName(), e);
            context.reply(ResultCode.INTERNAL_ERROR);
        }
    }
}
