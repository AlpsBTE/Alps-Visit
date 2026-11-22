package com.alpsbte.visit.paper.command;

import com.alpsbte.visit.common.util.Names;
import com.alpsbte.visit.paper.service.WarpService;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * {@code /warp} opens the menu, {@code /warp random} teleports to a random warp and {@code /warp <query>}
 * teleports to a warp, opens a city or searches.
 * <p>
 * {@code random} is handled by the query argument instead of a literal node, so that the query is the only child
 * and the suggestions keep their order (cities, then warps). "random" is a reserved name, so no warp or city can use it.
 */
@SuppressWarnings("UnstableApiUsage")
public final class WarpCommand implements AlpsCommand {
    private static final String RANDOM = "random";

    private final WarpService warpService;

    public WarpCommand(@NotNull WarpService warpService) {
        this.warpService = warpService;
    }

    @Override
    public @NotNull LiteralCommandNode<CommandSourceStack> node() {
        return Commands.literal("warp")
                .requires(source -> canUseAndIsPlayer(source.getSender()))
                .executes(ctx -> {
                    warpService.openMenu(Args.player(ctx));
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.argument("query", StringArgumentType.greedyString())
                        .suggests(Args.suggestInOrder(this::completions))
                        .executes(ctx -> {
                            String query = Args.string(ctx, "query");
                            if (Names.normalize(query).equals(RANDOM)) warpService.teleportRandom(Args.player(ctx));
                            else warpService.handleQuery(Args.player(ctx), query);
                            return Command.SINGLE_SUCCESS;
                        }))
                .build();
    }

    private Collection<String> completions() {
        List<String> names = new ArrayList<>(warpService.cache().index().completionNames());
        names.add(RANDOM);
        return names;
    }

    @Override
    public String description() {
        return "Teleports you to a warp or opens the warp menu.";
    }

    @Override
    public @NotNull Collection<String> aliases() {
        return List.of("warps");
    }

    @Override
    public String permission() {
        return PERMISSION_PREFIX + "warp";
    }
}
