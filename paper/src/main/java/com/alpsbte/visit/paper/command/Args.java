package com.alpsbte.visit.paper.command;

import com.alpsbte.visit.common.model.Area;
import com.alpsbte.visit.common.model.Country;
import com.alpsbte.visit.common.model.Region;
import com.alpsbte.visit.common.util.Names;
import com.alpsbte.visit.paper.lang.LangUtil;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.MessageComponentSerializer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;

import static net.kyori.adventure.text.Component.text;

/**
 * Shared argument and suggestion helpers.
 */
@SuppressWarnings("UnstableApiUsage")
public final class Args {
    private Args() {}

    private static final String REGION_ARG = "region";

    /**
     * Suggests the candidates whose normalized form starts with the normalized input (case- and accent-insensitive).
     */
    public static @NotNull SuggestionProvider<CommandSourceStack> suggest(@NotNull Supplier<Collection<String>> candidates) {
        return (ctx, builder) -> {
            String input = Names.normalize(builder.getRemaining());
            for (String candidate : candidates.get()) {
                if (Names.normalize(candidate).startsWith(input)) builder.suggest(candidate);
            }
            return builder.buildFuture();
        };
    }

    /**
     * Like {@link #suggest}, but keeps the order of the candidates.
     * <p>
     * {@link SuggestionsBuilder#build()} sorts suggestions alphabetically, so this builds the {@link Suggestions} itself.
     * Brigadier also sorts when it merges the suggestions of several sibling nodes, so the argument using this
     * must be the only child of its parent.
     */
    public static @NotNull SuggestionProvider<CommandSourceStack> suggestInOrder(@NotNull Supplier<Collection<String>> candidates) {
        return (ctx, builder) -> {
            String input = Names.normalize(builder.getRemaining());
            StringRange range = StringRange.between(builder.getStart(), builder.getInput().length());
            List<Suggestion> suggestions = new ArrayList<>();
            for (String candidate : candidates.get()) {
                if (Names.normalize(candidate).startsWith(input)) suggestions.add(new Suggestion(range, candidate));
            }
            return CompletableFuture.completedFuture(suggestions.isEmpty() ? builder.build() : new Suggestions(range, suggestions));
        };
    }

    /**
     * @return the executing player; commands using this require a player via {@code requires}
     */
    public static @NotNull Player player(@NotNull CommandContext<CommandSourceStack> ctx) {
        return (Player) ctx.getSource().getSender();
    }

    public static @NotNull String string(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull String name) {
        return StringArgumentType.getString(ctx, name);
    }

    /**
     * Receives the leaf node of an area branch and a function that resolves the chosen area (null if the region is invalid).
     */
    @FunctionalInterface
    public interface AreaLeaf {
        void decorate(@NotNull ArgumentBuilder<CommandSourceStack, ?> leaf,
                      @NotNull Function<CommandContext<CommandSourceStack>, @Nullable Area> area);
    }

    /**
     * Adds {@code AT <state> …}, {@code CH <canton> …} and {@code LI …} branches to the parent node.
     */
    public static void addAreaBranches(@NotNull ArgumentBuilder<CommandSourceStack, ?> parent, @NotNull AreaLeaf leaf) {
        for (Country country : Country.values()) {
            var countryNode = Commands.literal(country.code());
            if (country.hasRegions()) {
                RequiredArgumentBuilder<CommandSourceStack, String> regionNode = Commands.argument(REGION_ARG, StringArgumentType.word())
                        .suggests((ctx, builder) -> suggestRegions(ctx, builder, country));
                leaf.decorate(regionNode, ctx -> {
                    Region region = Region.parse(string(ctx, REGION_ARG), country);
                    return region == null ? null : Area.of(region);
                });
                countryNode.then(regionNode);
            } else {
                leaf.decorate(countryNode, ctx -> new Area(country, null));
            }
            parent.then(countryNode);
        }
    }

    /**
     * @return the raw region input of an area branch, for error messages
     */
    public static @NotNull String rawArea(@NotNull CommandContext<CommandSourceStack> ctx) {
        try {
            return string(ctx, REGION_ARG);
        } catch (IllegalArgumentException e) {
            return "?";
        }
    }

    private static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggestRegions(
            CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder, Country country) {
        String input = Names.normalize(builder.getRemaining());
        for (Region region : country.regions()) {
            if (!region.slug().startsWith(input) && !region.iso().toLowerCase().substring(3).startsWith(input)) continue;
            String name = LangUtil.getInstance().region(ctx.getSource().getSender(), region);
            builder.suggest(region.slug(), MessageComponentSerializer.message().serialize(text(name + " (" + region.iso() + ")")));
        }
        return builder.buildFuture();
    }
}
