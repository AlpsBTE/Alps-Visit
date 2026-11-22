package com.alpsbte.visit.paper.command;

import com.alpsbte.visit.common.model.Area;
import com.alpsbte.visit.common.model.Warp;
import com.alpsbte.visit.common.protocol.ResultCode;
import com.alpsbte.visit.common.util.Names;
import com.alpsbte.visit.paper.data.WarpCache;
import com.alpsbte.visit.paper.lang.LangPaths;
import com.alpsbte.visit.paper.service.AdminService;
import com.alpsbte.visit.paper.util.Chat;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * {@code /setwarp <name> <AT <state>|CH <canton>|LI> [display name]} creates a warp at the player's position.
 * {@code /setwarp <name>} moves an existing warp to the player's position. Moving has to be confirmed.
 */
@SuppressWarnings("UnstableApiUsage")
public final class SetWarpCommand implements AlpsCommand {
    static final String SYNTAX_CREATE = "/setwarp <name> <AT <state>|CH <canton>|LI> [display name]";
    private static final String SYNTAX_MOVE = "/setwarp <name>";

    private final AdminService adminService;
    private final WarpCache warpCache;

    public SetWarpCommand(@NotNull AdminService adminService, @NotNull WarpCache warpCache) {
        this.adminService = adminService;
        this.warpCache = warpCache;
    }

    @Override
    public @NotNull LiteralCommandNode<CommandSourceStack> node() {
        var nameNode = Commands.argument("name", StringArgumentType.word())
                .suggests(Args.suggest(() -> warpCache.index().warps().stream().map(Warp::name).toList()))
                .executes(this::moveExisting);
        Args.addAreaBranches(nameNode, (leaf, area) -> leaf
                .executes(ctx -> create(ctx, area.apply(ctx), null))
                .then(Commands.argument("displayName", StringArgumentType.greedyString())
                        .executes(ctx -> create(ctx, area.apply(ctx), Args.string(ctx, "displayName")))));

        return Usage.fill(Commands.literal("setwarp")
                .requires(source -> canUseAndIsPlayer(source.getSender()))
                .then(nameNode)
                .build(), Usage.of(SYNTAX_CREATE, SYNTAX_MOVE));
    }

    private int moveExisting(CommandContext<CommandSourceStack> ctx) {
        Player player = Args.player(ctx);
        String name = Args.string(ctx, "name");
        String normalized = Names.normalize(name);
        Optional<Warp> warp = warpCache.index().warps().stream().filter(w -> Names.normalize(w.name()).equals(normalized)).findFirst();
        if (warp.isEmpty()) {
            Chat.alert(player, LangPaths.Message.WARP_UNKNOWN_AREA, name, SYNTAX_CREATE.replace("<name>", name));
            return Command.SINGLE_SUCCESS;
        }
        adminService.setWarp(player, warp.get().name(), warp.get().area(), warp.get().displayName());
        return Command.SINGLE_SUCCESS;
    }

    private int create(CommandContext<CommandSourceStack> ctx, @Nullable Area area, @Nullable String displayName) {
        Player player = Args.player(ctx);
        String name = Args.string(ctx, "name");
        if (area == null) {
            Chat.result(player, ResultCode.INVALID_AREA, Args.rawArea(ctx));
            return Command.SINGLE_SUCCESS;
        }
        adminService.setWarp(player, name, area, displayName == null ? name : displayName);
        return Command.SINGLE_SUCCESS;
    }

    @Override
    public String description() {
        return "Creates a warp at your position or moves an existing one.";
    }

    @Override
    public String permission() {
        return PERMISSION_PREFIX + "warp.set";
    }
}
