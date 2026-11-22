package com.alpsbte.visit.paper.command;

import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.List;

@SuppressWarnings("UnstableApiUsage")
public final class CommandLauncher {
    private CommandLauncher() {}

    /**
     * Registers the given commands through Paper's lifecycle API.
     */
    public static void register(@NotNull JavaPlugin plugin, @NotNull List<AlpsCommand> alpsCommands) {
        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            final Commands commands = event.registrar();
            for (AlpsCommand cmd : alpsCommands) {
                commands.register(cmd.node(), cmd.description(), cmd.aliases());
            }
        });
    }
}
