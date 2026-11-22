package com.alpsbte.visit.paper.util;

import com.alpsbte.visit.common.protocol.ResultCode;
import com.alpsbte.visit.paper.config.ConfigUtil;
import com.alpsbte.visit.paper.lang.LangUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;

import static net.kyori.adventure.text.format.NamedTextColor.GREEN;
import static net.kyori.adventure.text.format.NamedTextColor.RED;

/**
 * Sends translated chat messages with the configured prefixes.
 * Translations may contain MiniMessage tags; arguments are escaped so they can't inject any.
 */
public final class Chat {
    private Chat() {}

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    public static void info(@NotNull CommandSender sender, @NotNull String key, @NotNull String... args) {
        sender.sendMessage(prefix(true).append(translate(sender, key, args).colorIfAbsent(GREEN)));
    }

    public static void alert(@NotNull CommandSender sender, @NotNull String key, @NotNull String... args) {
        sender.sendMessage(prefix(false).append(translate(sender, key, args).colorIfAbsent(RED)));
    }

    /**
     * Sends the translation of a proxy result: green for success, red otherwise.
     */
    public static void result(@NotNull CommandSender sender, @NotNull ResultCode code, @NotNull String... args) {
        if (code.isSuccess()) info(sender, code.langKey(), args);
        else alert(sender, code.langKey(), args);
    }

    /**
     * @return the translation as component, without prefix
     */
    public static @NotNull Component translate(@NotNull CommandSender sender, @NotNull String key, @NotNull String... args) {
        return MINI_MESSAGE.deserialize(text(sender, key, args));
    }

    /**
     * @return the translation as raw string, with escaped arguments filled in
     */
    public static @NotNull String text(@NotNull CommandSender sender, @NotNull String key, @NotNull String... args) {
        String[] escaped = Arrays.stream(args).map(MINI_MESSAGE::escapeTags).toArray(String[]::new);
        return LangUtil.getInstance().get(sender, key, escaped);
    }

    /**
     * @return the translation as plain text (tags stripped), for item names, lore and titles
     */
    public static @NotNull String plain(@NotNull CommandSender sender, @NotNull String key, @NotNull String... args) {
        return MINI_MESSAGE.stripTags(LangUtil.getInstance().get(sender, key, args));
    }

    private static Component prefix(boolean info) {
        var chat = ConfigUtil.main().chat();
        return MINI_MESSAGE.deserialize(info ? chat.infoPrefix() : chat.alertPrefix());
    }
}
