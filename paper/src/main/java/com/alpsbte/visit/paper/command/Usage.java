package com.alpsbte.visit.paper.command;

import com.alpsbte.visit.paper.lang.LangPaths;
import com.alpsbte.visit.paper.util.Chat;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.List;

import static net.kyori.adventure.text.Component.text;
import static net.kyori.adventure.text.format.NamedTextColor.GRAY;
import static net.kyori.adventure.text.format.NamedTextColor.YELLOW;

/**
 * Usage messages for incomplete commands.
 * <p>
 * Brigadier only reports "unknown or incomplete command" when a command stops at a node that can't be executed.
 * {@link #fill} makes every such node show the command's syntax instead.
 */
@SuppressWarnings("UnstableApiUsage")
public final class Usage {
    private Usage() {}

    /**
     * @param lines syntax lines, e.g. {@code /delwarp <name>}
     * @return a command that shows the given syntax lines; clicking a line puts its fixed part into the chat box
     */
    public static @NotNull Command<CommandSourceStack> of(@NotNull String... lines) {
        List<String> syntax = List.of(lines);
        return ctx -> {
            send(ctx.getSource().getSender(), syntax);
            return 0;
        };
    }

    public static void send(@NotNull CommandSender sender, @NotNull List<String> lines) {
        Chat.alert(sender, LangPaths.Message.USAGE);
        for (String line : lines) {
            sender.sendMessage(text("  " + line, GRAY)
                    .hoverEvent(HoverEvent.showText(text(Chat.plain(sender, LangPaths.Message.USAGE_CLICK), YELLOW)))
                    .clickEvent(ClickEvent.suggestCommand(fixedPart(line))));
        }
    }

    /**
     * Rebuilds the node and all its children so that every node without a command shows the given usage.
     */
    @SuppressWarnings("unchecked")
    public static <N extends CommandNode<CommandSourceStack>> @NotNull N fill(@NotNull N node, @NotNull Command<CommandSourceStack> usage) {
        ArgumentBuilder<CommandSourceStack, ?> builder = node.createBuilder();
        if (node.getCommand() == null) builder.executes(usage);
        for (CommandNode<CommandSourceStack> child : node.getChildren()) builder.then(fill(child, usage));
        return (N) builder.build();
    }

    /**
     * @return the part of a syntax line before the first placeholder, e.g. {@code /visitadmin city create }
     */
    private static String fixedPart(String line) {
        int end = line.length();
        for (char c : new char[]{'<', '[', '|'}) {
            int index = line.indexOf(c);
            if (index >= 0) end = Math.min(end, index);
        }
        String fixed = line.substring(0, end);
        int lastSpace = fixed.lastIndexOf(' ');
        return end == line.length() ? fixed : fixed.substring(0, lastSpace + 1);
    }
}
