package com.alpsbte.visit.paper.service;

import com.alpsbte.visit.common.model.Area;
import com.alpsbte.visit.common.protocol.CityField;
import com.alpsbte.visit.common.protocol.Labels;
import com.alpsbte.visit.common.protocol.ResultCode;
import com.alpsbte.visit.common.protocol.WarpField;
import com.alpsbte.visit.common.util.Names;
import com.alpsbte.visit.paper.data.Confirmations;
import com.alpsbte.visit.paper.lang.LangPaths;
import com.alpsbte.visit.paper.messaging.PaperMessenger;
import com.alpsbte.visit.paper.util.Chat;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Warp and city management actions. Permissions are checked by the commands.
 */
public final class AdminService {
    private final PaperMessenger messenger;
    private final Confirmations confirmations;

    public AdminService(@NotNull PaperMessenger messenger, @NotNull Confirmations confirmations) {
        this.messenger = messenger;
        this.confirmations = confirmations;
    }

    /**
     * Creates a warp at the player's position. If the warp exists, moving it has to be confirmed by repeating the command.
     */
    public void setWarp(@NotNull Player player, @NotNull String name, @NotNull Area area, @NotNull String displayName) {
        String action = "setwarp:" + Names.normalize(name);
        boolean overwrite = confirmations.isConfirmed(player.getUniqueId(), action);
        messenger.request(player, Labels.WARP_SET,
                out -> out.writeString(name).writeString(area.code()).writeString(displayName)
                        .writeLocation(PaperMessenger.toWarpLocation(player.getLocation())).writeBoolean(overwrite),
                response -> {
                    if (response.code() == ResultCode.WARP_EXISTS) {
                        confirmations.arm(player.getUniqueId(), action);
                        Chat.alert(player, LangPaths.Message.CONFIRM_OVERWRITE_WARP, response.args()[0], String.valueOf(confirmations.seconds()));
                        return;
                    }
                    Chat.result(player, response.code(), response.args());
                });
    }

    public void deleteWarp(@NotNull Player player, @NotNull String name) {
        String action = "delwarp:" + Names.normalize(name);
        if (!confirmations.isConfirmed(player.getUniqueId(), action)) {
            confirmations.arm(player.getUniqueId(), action);
            Chat.alert(player, LangPaths.Message.CONFIRM_DELETE_WARP, name, String.valueOf(confirmations.seconds()));
            return;
        }
        request(player, Labels.WARP_DELETE, name, null, null);
    }

    public void editWarp(@NotNull Player player, @NotNull String warp, @NotNull WarpField field, @NotNull String value) {
        messenger.request(player, Labels.WARP_EDIT,
                out -> out.writeString(warp).writeString(field.name()).writeString(value)
                        .writeLocation(PaperMessenger.toWarpLocation(player.getLocation())),
                response -> Chat.result(player, response.code(), response.args()));
    }

    public void alias(@NotNull Player player, @NotNull String warp, @NotNull String alias, boolean add) {
        messenger.request(player, Labels.WARP_ALIAS,
                out -> out.writeString(warp).writeString(alias).writeBoolean(add),
                response -> Chat.result(player, response.code(), response.args()));
    }

    public void createCity(@NotNull Player player, @NotNull String name, @NotNull Area area, @NotNull String displayName) {
        messenger.request(player, Labels.CITY_CREATE,
                out -> out.writeString(name).writeString(area.code()).writeString(displayName),
                response -> Chat.result(player, response.code(), response.args()));
    }

    public void deleteCity(@NotNull Player player, @NotNull String name) {
        String action = "delcity:" + Names.normalize(name);
        if (!confirmations.isConfirmed(player.getUniqueId(), action)) {
            confirmations.arm(player.getUniqueId(), action);
            Chat.alert(player, LangPaths.Message.CONFIRM_DELETE_CITY, name, String.valueOf(confirmations.seconds()));
            return;
        }
        request(player, Labels.CITY_DELETE, name, null, null);
    }

    public void editCity(@NotNull Player player, @NotNull String city, @NotNull CityField field, @NotNull String value) {
        request(player, Labels.CITY_EDIT, city, field.name(), value);
    }

    private void request(Player player, String label, String name, String field, String value) {
        messenger.request(player, label, out -> {
            out.writeString(name);
            if (field != null) out.writeString(field).writeString(value);
        }, response -> Chat.result(player, response.code(), response.args()));
    }
}
