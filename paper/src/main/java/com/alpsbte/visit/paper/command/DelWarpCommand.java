package com.alpsbte.visit.paper.command;

import com.alpsbte.visit.common.model.Warp;
import com.alpsbte.visit.paper.data.WarpCache;
import com.alpsbte.visit.paper.service.AdminService;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.jetbrains.annotations.NotNull;

/**
 * {@code /delwarp <name>} deletes a warp after confirmation.
 */
@SuppressWarnings("UnstableApiUsage")
public final class DelWarpCommand implements AlpsCommand {
    private final AdminService adminService;
    private final WarpCache warpCache;

    public DelWarpCommand(@NotNull AdminService adminService, @NotNull WarpCache warpCache) {
        this.adminService = adminService;
        this.warpCache = warpCache;
    }

    @Override
    public @NotNull LiteralCommandNode<CommandSourceStack> node() {
        return Commands.literal("delwarp")
                .requires(source -> canUseAndIsPlayer(source.getSender()))
                .executes(Usage.of("/delwarp <name>"))
                .then(Commands.argument("name", StringArgumentType.word())
                        .suggests(Args.suggest(() -> warpCache.index().warps().stream().map(Warp::name).toList()))
                        .executes(ctx -> {
                            adminService.deleteWarp(Args.player(ctx), Args.string(ctx, "name"));
                            return Command.SINGLE_SUCCESS;
                        }))
                .build();
    }

    @Override
    public String description() {
        return "Deletes a warp.";
    }

    @Override
    public String permission() {
        return PERMISSION_PREFIX + "warp.delete";
    }
}
