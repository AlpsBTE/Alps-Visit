package com.alpsbte.visit.velocity.handler;

import com.alpsbte.visit.common.model.Home;
import com.alpsbte.visit.common.model.Warp;
import com.alpsbte.visit.common.model.WarpLocation;
import com.alpsbte.visit.common.protocol.ResultCode;
import com.alpsbte.visit.common.protocol.TeleportKind;
import com.alpsbte.visit.velocity.data.BackStore;
import com.alpsbte.visit.velocity.data.HomeStore;
import com.alpsbte.visit.velocity.data.WarpStore;
import com.alpsbte.visit.velocity.messaging.RequestContext;
import com.alpsbte.visit.velocity.teleport.TeleportService;
import org.jetbrains.annotations.NotNull;

import java.sql.SQLException;
import java.util.Optional;

/**
 * Handles warp, home and back teleport requests.
 */
public final class TeleportHandler {
    private final WarpStore warpStore;
    private final HomeStore homeStore;
    private final BackStore backStore;
    private final TeleportService teleportService;

    public TeleportHandler(@NotNull WarpStore warpStore, @NotNull HomeStore homeStore, @NotNull BackStore backStore, @NotNull TeleportService teleportService) {
        this.warpStore = warpStore;
        this.homeStore = homeStore;
        this.backStore = backStore;
        this.teleportService = teleportService;
    }

    public void warp(@NotNull RequestContext context) {
        int warpId = context.in().readInt();
        WarpLocation from = context.readLocation();
        Optional<Warp> warp = warpStore.index().warp(warpId);
        if (warp.isEmpty()) {
            context.reply(ResultCode.WARP_NOT_FOUND, String.valueOf(warpId));
            return;
        }
        teleportService.teleport(context, from, warp.get().location(), TeleportKind.WARP, warp.get().displayName());
    }

    public void home(@NotNull RequestContext context) throws SQLException {
        String name = context.in().readString();
        WarpLocation from = context.readLocation();
        Optional<Home> home = homeStore.find(context.player().getUniqueId(), name);
        if (home.isEmpty()) {
            context.reply(ResultCode.HOME_NOT_FOUND, name);
            return;
        }
        teleportService.teleport(context, from, home.get().location(), TeleportKind.HOME, home.get().name());
    }

    public void back(@NotNull RequestContext context) {
        WarpLocation from = context.readLocation();
        WarpLocation target = backStore.get(context.player().getUniqueId());
        if (target == null) {
            context.reply(ResultCode.NO_BACK_LOCATION);
            return;
        }
        teleportService.teleport(context, from, target, TeleportKind.BACK, "");
    }

    /**
     * The player was teleported by something other than Alps-Visit; remember where they came from.
     */
    public void backUpdate(@NotNull RequestContext context) {
        backStore.set(context.player().getUniqueId(), context.readLocation());
    }
}
