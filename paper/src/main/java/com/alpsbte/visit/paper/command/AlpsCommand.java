package com.alpsbte.visit.paper.command;

import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;

/**
 * A Brigadier command registered through Paper's lifecycle API (same pattern as Alps-Essentials).
 */
@SuppressWarnings("UnstableApiUsage")
public interface AlpsCommand {
    /**
     * The permission prefix for all commands.
     */
    String PERMISSION_PREFIX = "alpsbte.";

    @NotNull LiteralCommandNode<CommandSourceStack> node();

    @Nullable String description();

    default @NotNull Collection<String> aliases() {
        return Collections.emptyList();
    }

    /**
     * @return the permission required for the root command, or null if everyone may use it
     */
    default @Nullable String permission() {
        return null;
    }

    default boolean canUse(final CommandSender sender) {
        final String permission = this.permission();
        return permission == null || sender.hasPermission(permission);
    }

    default boolean canUseAndIsPlayer(final CommandSender sender) {
        return sender instanceof Player && this.canUse(sender);
    }
}
