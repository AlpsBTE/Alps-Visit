package com.alpsbte.visit.paper.service;

import com.alpsbte.visit.common.model.Home;
import com.alpsbte.visit.common.protocol.Labels;
import com.alpsbte.visit.common.protocol.PacketReader;
import com.alpsbte.visit.common.protocol.ResultCode;
import com.alpsbte.visit.common.util.Names;
import com.alpsbte.visit.paper.config.ConfigUtil;
import com.alpsbte.visit.paper.data.Confirmations;
import com.alpsbte.visit.paper.data.HomeCache;
import com.alpsbte.visit.paper.lang.LangPaths;
import com.alpsbte.visit.paper.messaging.PaperMessenger;
import com.alpsbte.visit.paper.util.Chat;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Home and /back related player actions, shared by commands and menus.
 */
public final class HomeService {
    private static final String LIMIT_PERMISSION_PREFIX = "alpsbte.home.limit.";

    private final PaperMessenger messenger;
    private final HomeCache homeCache;
    private final Confirmations confirmations;

    public HomeService(@NotNull PaperMessenger messenger, @NotNull HomeCache homeCache, @NotNull Confirmations confirmations) {
        this.messenger = messenger;
        this.homeCache = homeCache;
        this.confirmations = confirmations;
    }

    public @NotNull HomeCache cache() {
        return homeCache;
    }

    public void teleport(@NotNull Player player, @NotNull String name) {
        messenger.request(player, Labels.HOME_TELEPORT,
                out -> out.writeString(name).writeLocation(PaperMessenger.toWarpLocation(player.getLocation())),
                response -> {
                    if (response.code() != ResultCode.TELEPORTING) Chat.result(player, response.code(), response.args());
                });
    }

    public void back(@NotNull Player player) {
        messenger.request(player, Labels.BACK_TELEPORT,
                out -> out.writeLocation(PaperMessenger.toWarpLocation(player.getLocation())),
                response -> {
                    if (response.code() != ResultCode.TELEPORTING) Chat.result(player, response.code(), response.args());
                });
    }

    /**
     * Loads the player's homes and passes them to the callback on the main thread.
     */
    public void list(@NotNull Player player, @NotNull Consumer<List<Home>> callback) {
        messenger.request(player, Labels.HOME_LIST, out -> {}, response -> {
            if (!response.code().isSuccess()) {
                Chat.result(player, response.code(), response.args());
                return;
            }
            List<Home> homes = readHomes(response);
            homeCache.set(player.getUniqueId(), homes);
            callback.accept(homes);
        });
    }

    /**
     * Refreshes the home names used for tab completion.
     */
    public void refreshCache(@NotNull Player player) {
        messenger.request(player, Labels.HOME_LIST, out -> {}).thenAccept(response -> {
            if (response.code().isSuccess()) homeCache.set(player.getUniqueId(), readHomes(response));
        });
    }

    /**
     * Sets a home at the player's position. Overwriting an existing home has to be confirmed by repeating the command.
     */
    public void set(@NotNull Player player, @NotNull String name) {
        if (!ConfigUtil.main().homes().allowsWorld(player.getWorld().getName())) {
            Chat.alert(player, LangPaths.Message.HOME_WORLD_NOT_ALLOWED);
            return;
        }
        String action = "sethome:" + Names.normalize(name);
        boolean overwrite = confirmations.isConfirmed(player.getUniqueId(), action);
        int limit = homeLimit(player);
        messenger.request(player, Labels.HOME_SET,
                out -> out.writeString(name).writeLocation(PaperMessenger.toWarpLocation(player.getLocation())).writeBoolean(overwrite).writeInt(limit),
                response -> {
                    if (response.code() == ResultCode.HOME_EXISTS) {
                        confirmations.arm(player.getUniqueId(), action);
                        Chat.alert(player, LangPaths.Message.CONFIRM_OVERWRITE_HOME, response.args()[0], String.valueOf(confirmations.seconds()));
                        return;
                    }
                    if (response.code().isSuccess()) homeCache.add(player.getUniqueId(), response.args()[0]);
                    Chat.result(player, response.code(), response.args());
                });
    }

    public void delete(@NotNull Player player, @NotNull String name, @NotNull Runnable onSuccess) {
        messenger.request(player, Labels.HOME_DELETE, out -> out.writeString(name), response -> {
            if (response.code().isSuccess()) {
                homeCache.remove(player.getUniqueId(), response.args()[0]);
                onSuccess.run();
            }
            Chat.result(player, response.code(), response.args());
        });
    }

    /**
     * @return the highest {@code alpsbte.home.limit.<n>} permission of the player, or the configured default
     */
    public static int homeLimit(@NotNull Player player) {
        int limit = -1;
        for (PermissionAttachmentInfo permission : player.getEffectivePermissions()) {
            String name = permission.getPermission();
            if (!permission.getValue() || !name.startsWith(LIMIT_PERMISSION_PREFIX)) continue;
            try {
                limit = Math.max(limit, Integer.parseInt(name.substring(LIMIT_PERMISSION_PREFIX.length())));
            } catch (NumberFormatException ignored) {
                // not a number, e.g. alpsbte.home.limit.*
            }
        }
        return limit >= 0 ? limit : Math.max(0, ConfigUtil.main().homes().maxHomes());
    }

    private static List<Home> readHomes(PacketReader.Response response) {
        int count = response.body().readInt();
        List<Home> homes = new ArrayList<>(count);
        for (int i = 0; i < count; i++) homes.add(response.body().readHome());
        return homes;
    }
}
