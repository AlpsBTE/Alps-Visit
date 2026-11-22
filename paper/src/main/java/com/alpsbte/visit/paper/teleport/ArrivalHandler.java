package com.alpsbte.visit.paper.teleport;

import com.alpsbte.visit.common.model.WarpLocation;
import com.alpsbte.visit.common.protocol.TeleportKind;
import com.alpsbte.visit.paper.AlpsVisit;
import com.alpsbte.visit.paper.config.ConfigUtil;
import com.alpsbte.visit.paper.config.MainConfig;
import com.alpsbte.visit.paper.lang.LangPaths;
import com.alpsbte.visit.paper.util.Chat;
import com.alpsbte.visit.paper.util.SmallCaps;
import net.kyori.adventure.key.InvalidKeyException;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static net.kyori.adventure.text.Component.text;
import static net.kyori.adventure.text.format.NamedTextColor.GRAY;
import static net.kyori.adventure.text.format.TextDecoration.BOLD;

/**
 * Performs teleports sent by the proxy and gives the player feedback (chat message, title, sound).
 */
public final class ArrivalHandler {
    /** Alps BTE brand red, used for the warp name in the arrival title. */
    private static final TextColor ALPS_RED = TextColor.color(0xD0252B);

    private final AlpsVisit plugin;
    /** Players currently being teleported by Alps-Visit; their teleport must not overwrite /back. */
    private final Set<UUID> teleporting = ConcurrentHashMap.newKeySet();

    public ArrivalHandler(@NotNull AlpsVisit plugin) {
        this.plugin = plugin;
    }

    public boolean isTeleporting(@NotNull UUID player) {
        return teleporting.contains(player);
    }

    /**
     * Teleports the player. Must be called on the main thread.
     *
     * @param reference warp display name or home name
     */
    public void teleport(@NotNull UUID playerId, @NotNull TeleportKind kind, @NotNull String reference, @NotNull WarpLocation target) {
        Player player = Bukkit.getPlayer(playerId);
        if (player == null) return;

        World world = Bukkit.getWorld(target.world());
        if (world == null) {
            Chat.alert(player, LangPaths.Message.WORLD_NOT_FOUND, target.world());
            return;
        }

        Location location = new Location(world, target.x(), target.y(), target.z(), target.yaw(), target.pitch());
        teleporting.add(playerId);
        player.teleportAsync(location, PlayerTeleportEvent.TeleportCause.PLUGIN).whenComplete((success, error) ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    teleporting.remove(playerId);
                    if (!player.isOnline()) return;
                    if (error != null || !Boolean.TRUE.equals(success)) {
                        Chat.alert(player, LangPaths.Message.TELEPORT_FAILED);
                        return;
                    }
                    welcome(player, kind, reference);
                }));
    }

    private void welcome(Player player, TeleportKind kind, String reference) {
        MainConfig.TeleportSection config = ConfigUtil.main().teleport();
        switch (kind) {
            case WARP -> {
                Chat.info(player, LangPaths.Message.WARP_WELCOME, reference);
                if (config.title().enabled()) showWelcomeTitle(player, reference, config.title());
            }
            case HOME -> Chat.info(player, LangPaths.Message.HOME_TELEPORTED, reference);
            case BACK -> Chat.info(player, LangPaths.Message.BACK_TELEPORTED);
        }
        playSound(player, config);
    }

    private static void showWelcomeTitle(Player player, String displayName, MainConfig.TitleSection config) {
        String welcome = Chat.plain(player, LangPaths.Title.WELCOME);
        if (config.smallCapsSubtitle()) welcome = SmallCaps.convert(welcome);
        Component title = text(displayName, ALPS_RED, BOLD);
        Component subtitle = text(welcome, GRAY);
        player.showTitle(Title.title(title, subtitle, Title.Times.times(
                ticks(config.fadeInTicks()), ticks(config.stayTicks()), ticks(config.fadeOutTicks()))));
    }

    private void playSound(Player player, MainConfig.TeleportSection config) {
        if (config.sound() == null || config.sound().isBlank()) return;
        try {
            player.playSound(Sound.sound(Key.key(config.sound()), Sound.Source.MASTER, config.volume(), config.pitch()), Sound.Emitter.self());
        } catch (InvalidKeyException e) {
            plugin.getComponentLogger().warn("Invalid teleport sound in config.yml: {}", config.sound());
        }
    }

    private static Duration ticks(int ticks) {
        return Duration.ofMillis(Math.max(0, ticks) * 50L);
    }
}
