package com.alpsbte.visit.paper.command;

import com.alpsbte.visit.paper.menu.HomeMenu;
import com.alpsbte.visit.paper.service.HomeService;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

/**
 * {@code /home [name]}, {@code /sethome <name>}, {@code /delhome <name>} and {@code /back}.
 */
@SuppressWarnings("UnstableApiUsage")
public final class HomeCommands {
    private HomeCommands() {}

    private static SuggestionProvider<CommandSourceStack> homeSuggestions(HomeService homeService) {
        return (ctx, builder) -> Args.suggest(() -> homeService.cache().names(((Player) ctx.getSource().getSender()).getUniqueId()))
                .getSuggestions(ctx, builder);
    }

    private static String name(CommandContext<CommandSourceStack> ctx) {
        return Args.string(ctx, "name");
    }

    public static final class Home implements AlpsCommand {
        private final HomeService homeService;

        public Home(@NotNull HomeService homeService) {
            this.homeService = homeService;
        }

        @Override
        public @NotNull LiteralCommandNode<CommandSourceStack> node() {
            return Commands.literal("home")
                    .requires(source -> canUseAndIsPlayer(source.getSender()))
                    .executes(ctx -> {
                        HomeMenu.open(Args.player(ctx), homeService, null);
                        return Command.SINGLE_SUCCESS;
                    })
                    .then(Commands.argument("name", StringArgumentType.word())
                            .suggests(homeSuggestions(homeService))
                            .executes(ctx -> {
                                homeService.teleport(Args.player(ctx), name(ctx));
                                return Command.SINGLE_SUCCESS;
                            }))
                    .build();
        }

        @Override
        public String description() {
            return "Teleports you to one of your homes or lists them.";
        }

        @Override
        public @NotNull Collection<String> aliases() {
            return List.of("homes");
        }

        @Override
        public String permission() {
            return PERMISSION_PREFIX + "home";
        }
    }

    public static final class SetHome implements AlpsCommand {
        private final HomeService homeService;

        public SetHome(@NotNull HomeService homeService) {
            this.homeService = homeService;
        }

        @Override
        public @NotNull LiteralCommandNode<CommandSourceStack> node() {
            return Commands.literal("sethome")
                    .requires(source -> canUseAndIsPlayer(source.getSender()))
                    .executes(Usage.of("/sethome <name>"))
                    .then(Commands.argument("name", StringArgumentType.word())
                            .suggests(homeSuggestions(homeService))
                            .executes(ctx -> {
                                homeService.set(Args.player(ctx), name(ctx));
                                return Command.SINGLE_SUCCESS;
                            }))
                    .build();
        }

        @Override
        public String description() {
            return "Sets a home at your position.";
        }

        @Override
        public String permission() {
            return PERMISSION_PREFIX + "home";
        }
    }

    public static final class DelHome implements AlpsCommand {
        private final HomeService homeService;

        public DelHome(@NotNull HomeService homeService) {
            this.homeService = homeService;
        }

        @Override
        public @NotNull LiteralCommandNode<CommandSourceStack> node() {
            return Commands.literal("delhome")
                    .requires(source -> canUseAndIsPlayer(source.getSender()))
                    .executes(Usage.of("/delhome <name>"))
                    .then(Commands.argument("name", StringArgumentType.word())
                            .suggests(homeSuggestions(homeService))
                            .executes(ctx -> {
                                homeService.delete(Args.player(ctx), name(ctx), () -> {});
                                return Command.SINGLE_SUCCESS;
                            }))
                    .build();
        }

        @Override
        public String description() {
            return "Deletes one of your homes.";
        }

        @Override
        public String permission() {
            return PERMISSION_PREFIX + "home";
        }
    }

    public static final class Back implements AlpsCommand {
        private final HomeService homeService;

        public Back(@NotNull HomeService homeService) {
            this.homeService = homeService;
        }

        @Override
        public @NotNull LiteralCommandNode<CommandSourceStack> node() {
            return Commands.literal("back")
                    .requires(source -> canUseAndIsPlayer(source.getSender()))
                    .executes(ctx -> {
                        homeService.back(Args.player(ctx));
                        return Command.SINGLE_SUCCESS;
                    })
                    .build();
        }

        @Override
        public String description() {
            return "Teleports you back to where you were before your last teleport.";
        }

        @Override
        public String permission() {
            return PERMISSION_PREFIX + "back";
        }
    }
}
