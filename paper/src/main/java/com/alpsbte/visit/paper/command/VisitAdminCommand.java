package com.alpsbte.visit.paper.command;

import com.alpsbte.visit.common.model.Area;
import com.alpsbte.visit.common.model.City;
import com.alpsbte.visit.common.model.Warp;
import com.alpsbte.visit.common.model.WarpIndex;
import com.alpsbte.visit.common.model.WarpLocation;
import com.alpsbte.visit.common.protocol.CityField;
import com.alpsbte.visit.common.protocol.Labels;
import com.alpsbte.visit.common.protocol.ResultCode;
import com.alpsbte.visit.common.protocol.WarpField;
import com.alpsbte.visit.paper.AlpsVisit;
import com.alpsbte.visit.paper.config.ConfigUtil;
import com.alpsbte.visit.paper.data.WarpCache;
import com.alpsbte.visit.paper.lang.LangPaths;
import com.alpsbte.visit.paper.lang.LangUtil;
import com.alpsbte.visit.paper.messaging.PaperMessenger;
import com.alpsbte.visit.paper.service.AdminService;
import com.alpsbte.visit.paper.util.Chat;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;

import java.util.List;
import java.util.Optional;

/**
 * Warp and city management:
 * <pre>
 * /visitadmin warp &lt;warp&gt; info|location|removecity
 * /visitadmin warp &lt;warp&gt; name &lt;name&gt; | displayname &lt;text&gt; | city &lt;city&gt; | item &lt;item|default&gt;
 * /visitadmin warp &lt;warp&gt; area &lt;AT &lt;state&gt;|CH &lt;canton&gt;|LI&gt;
 * /visitadmin warp &lt;warp&gt; alias add|remove &lt;alias&gt;
 * /visitadmin city create &lt;name&gt; &lt;AT &lt;state&gt;|CH &lt;canton&gt;|LI&gt; [display name]
 * /visitadmin city &lt;city&gt; info|delete|removemainwarp
 * /visitadmin city &lt;city&gt; name &lt;name&gt; | displayname &lt;text&gt; | mainwarp &lt;warp&gt; | item &lt;item|default&gt;
 * /visitadmin city &lt;city&gt; area &lt;AT &lt;state&gt;|CH &lt;canton&gt;|LI&gt;
 * /visitadmin reload|resync
 * </pre>
 */
@SuppressWarnings("UnstableApiUsage")
public final class VisitAdminCommand implements AlpsCommand {
    private static final String DEFAULT_ITEM = "default";
    private static final String AREA = "<AT <state>|CH <canton>|LI>";
    private static final String[] WARP_SYNTAX = {
            "/visitadmin warp <warp> info|location|removecity",
            "/visitadmin warp <warp> name <name>",
            "/visitadmin warp <warp> displayname <text>",
            "/visitadmin warp <warp> city <city>",
            "/visitadmin warp <warp> item <MATERIAL|head(id)|default>",
            "/visitadmin warp <warp> area " + AREA,
            "/visitadmin warp <warp> alias add|remove <alias>",
    };
    private static final String[] CITY_SYNTAX = {
            "/visitadmin city create <name> " + AREA + " [display name]",
            "/visitadmin city <city> info|delete|removemainwarp",
            "/visitadmin city <city> name <name>",
            "/visitadmin city <city> displayname <text>",
            "/visitadmin city <city> mainwarp <warp>",
            "/visitadmin city <city> item <MATERIAL|head(id)|default>",
            "/visitadmin city <city> area " + AREA,
    };
    private static final String MISC_SYNTAX = "/visitadmin reload|resync";

    private final AlpsVisit plugin;
    private final AdminService adminService;
    private final WarpCache warpCache;
    private final PaperMessenger messenger;

    public VisitAdminCommand(@NotNull AlpsVisit plugin, @NotNull AdminService adminService, @NotNull WarpCache warpCache, @NotNull PaperMessenger messenger) {
        this.plugin = plugin;
        this.adminService = adminService;
        this.warpCache = warpCache;
        this.messenger = messenger;
    }

    @Override
    public @NotNull LiteralCommandNode<CommandSourceStack> node() {
        List<String> all = new java.util.ArrayList<>(List.of(WARP_SYNTAX));
        all.addAll(List.of(CITY_SYNTAX));
        all.add(MISC_SYNTAX);
        return Commands.literal("visitadmin")
                .requires(source -> canUseAndIsPlayer(source.getSender()))
                .executes(Usage.of(all.toArray(String[]::new)))
                .then(Usage.fill(warpNode().build(), Usage.of(WARP_SYNTAX)))
                .then(Usage.fill(cityNode().build(), Usage.of(CITY_SYNTAX)))
                .then(Commands.literal("reload").executes(this::reload))
                .then(Commands.literal("resync").executes(this::resync))
                .build();
    }

    // ---------------------------------------------------------------- warps

    private LiteralArgumentBuilder<CommandSourceStack> warpNode() {
        var warp = Commands.argument("warp", StringArgumentType.word())
                .suggests(Args.suggest(() -> warpCache.index().warps().stream().map(Warp::name).toList()));

        warp.then(Commands.literal("info").executes(this::warpInfo));
        warp.then(Commands.literal("location").executes(ctx -> editWarp(ctx, WarpField.LOCATION, "")));
        warp.then(Commands.literal("removecity").executes(ctx -> editWarp(ctx, WarpField.CITY, "")));
        warp.then(Commands.literal("name").then(Commands.argument("value", StringArgumentType.word())
                .executes(ctx -> editWarp(ctx, WarpField.NAME, Args.string(ctx, "value")))));
        warp.then(Commands.literal("displayname").then(Commands.argument("value", StringArgumentType.greedyString())
                .executes(ctx -> editWarp(ctx, WarpField.DISPLAY_NAME, Args.string(ctx, "value")))));
        warp.then(Commands.literal("city").then(Commands.argument("value", StringArgumentType.word())
                .suggests(Args.suggest(() -> warpCache.index().cities().stream().map(City::name).toList()))
                .executes(ctx -> editWarp(ctx, WarpField.CITY, Args.string(ctx, "value")))));
        warp.then(Commands.literal("item").then(Commands.argument("value", StringArgumentType.greedyString())
                .suggests(Args.suggest(() -> List.of(DEFAULT_ITEM)))
                .executes(ctx -> editWarp(ctx, WarpField.ITEM, item(Args.string(ctx, "value"))))));

        var area = Commands.literal("area");
        Args.addAreaBranches(area, (leaf, resolver) -> leaf.executes(ctx -> {
            Area resolved = resolver.apply(ctx);
            if (resolved == null) return invalidArea(ctx);
            return editWarp(ctx, WarpField.AREA, resolved.code());
        }));
        warp.then(area);

        warp.then(Commands.literal("alias")
                .then(Commands.literal("add").then(Commands.argument("alias", StringArgumentType.word())
                        .executes(ctx -> alias(ctx, true))))
                .then(Commands.literal("remove").then(Commands.argument("alias", StringArgumentType.word())
                        .suggests((ctx, builder) -> Args.suggest(() -> warpCache.index().findWarp(Args.string(ctx, "warp"))
                                .map(Warp::aliases).orElse(List.of())).getSuggestions(ctx, builder))
                        .executes(ctx -> alias(ctx, false)))));

        return Commands.literal("warp").then(warp);
    }

    private int editWarp(CommandContext<CommandSourceStack> ctx, WarpField field, String value) {
        adminService.editWarp(Args.player(ctx), Args.string(ctx, "warp"), field, value);
        return Command.SINGLE_SUCCESS;
    }

    private int alias(CommandContext<CommandSourceStack> ctx, boolean add) {
        adminService.alias(Args.player(ctx), Args.string(ctx, "warp"), Args.string(ctx, "alias"), add);
        return Command.SINGLE_SUCCESS;
    }

    private int warpInfo(CommandContext<CommandSourceStack> ctx) {
        Player player = Args.player(ctx);
        String name = Args.string(ctx, "warp");
        WarpIndex index = warpCache.index();
        Optional<Warp> found = index.findWarp(name);
        if (found.isEmpty()) {
            Chat.result(player, ResultCode.WARP_NOT_FOUND, name);
            return Command.SINGLE_SUCCESS;
        }
        Warp warp = found.get();
        String none = Chat.plain(player, LangPaths.Info.NONE);
        WarpLocation loc = warp.location();
        Chat.info(player, LangPaths.Info.WARP_HEADER, warp.name(), warp.displayName());
        Chat.info(player, LangPaths.Info.ALIASES, warp.aliases().isEmpty() ? none : String.join(", ", warp.aliases()));
        Chat.info(player, LangPaths.Info.AREA, LangUtil.getInstance().area(player, warp.area()) + " (" + warp.area().code() + ")");
        Chat.info(player, LangPaths.Info.CITY, warp.cityId() == null ? none : index.city(warp.cityId()).map(City::name).orElse(none));
        Chat.info(player, LangPaths.Info.LOCATION, format(loc.x()), format(loc.y()), format(loc.z()), loc.world(), loc.server());
        Chat.info(player, LangPaths.Info.ITEM, warp.item() == null ? none : warp.item());
        return Command.SINGLE_SUCCESS;
    }

    // ---------------------------------------------------------------- cities

    private LiteralArgumentBuilder<CommandSourceStack> cityNode() {
        var create = Commands.literal("create");
        var createName = Commands.argument("name", StringArgumentType.word());
        Args.addAreaBranches(createName, (leaf, resolver) -> leaf
                .executes(ctx -> createCity(ctx, resolver.apply(ctx), null))
                .then(Commands.argument("displayName", StringArgumentType.greedyString())
                        .executes(ctx -> createCity(ctx, resolver.apply(ctx), Args.string(ctx, "displayName")))));
        create.then(createName);

        var city = Commands.argument("city", StringArgumentType.word())
                .suggests(Args.suggest(() -> warpCache.index().cities().stream().map(City::name).toList()));
        city.then(Commands.literal("info").executes(this::cityInfo));
        city.then(Commands.literal("delete").executes(ctx -> {
            adminService.deleteCity(Args.player(ctx), Args.string(ctx, "city"));
            return Command.SINGLE_SUCCESS;
        }));
        city.then(Commands.literal("removemainwarp").executes(ctx -> editCity(ctx, CityField.MAIN_WARP, "")));
        city.then(Commands.literal("name").then(Commands.argument("value", StringArgumentType.word())
                .executes(ctx -> editCity(ctx, CityField.NAME, Args.string(ctx, "value")))));
        city.then(Commands.literal("displayname").then(Commands.argument("value", StringArgumentType.greedyString())
                .executes(ctx -> editCity(ctx, CityField.DISPLAY_NAME, Args.string(ctx, "value")))));
        city.then(Commands.literal("mainwarp").then(Commands.argument("value", StringArgumentType.word())
                .suggests((ctx, builder) -> Args.suggest(() -> warpCache.index().findCity(Args.string(ctx, "city"))
                        .map(c -> warpCache.index().warpsOfCity(c).stream().map(Warp::name).toList()).orElse(List.of()))
                        .getSuggestions(ctx, builder))
                .executes(ctx -> editCity(ctx, CityField.MAIN_WARP, Args.string(ctx, "value")))));
        city.then(Commands.literal("item").then(Commands.argument("value", StringArgumentType.greedyString())
                .suggests(Args.suggest(() -> List.of(DEFAULT_ITEM)))
                .executes(ctx -> editCity(ctx, CityField.ITEM, item(Args.string(ctx, "value"))))));

        var area = Commands.literal("area");
        Args.addAreaBranches(area, (leaf, resolver) -> leaf.executes(ctx -> {
            Area resolved = resolver.apply(ctx);
            if (resolved == null) return invalidArea(ctx);
            return editCity(ctx, CityField.AREA, resolved.code());
        }));
        city.then(area);

        return Commands.literal("city").then(create).then(city);
    }

    private int createCity(CommandContext<CommandSourceStack> ctx, @Nullable Area area, @Nullable String displayName) {
        if (area == null) return invalidArea(ctx);
        String name = Args.string(ctx, "name");
        adminService.createCity(Args.player(ctx), name, area, displayName == null ? name : displayName);
        return Command.SINGLE_SUCCESS;
    }

    private int editCity(CommandContext<CommandSourceStack> ctx, CityField field, String value) {
        adminService.editCity(Args.player(ctx), Args.string(ctx, "city"), field, value);
        return Command.SINGLE_SUCCESS;
    }

    private int cityInfo(CommandContext<CommandSourceStack> ctx) {
        Player player = Args.player(ctx);
        String name = Args.string(ctx, "city");
        WarpIndex index = warpCache.index();
        Optional<City> found = index.findCity(name);
        if (found.isEmpty()) {
            Chat.result(player, ResultCode.CITY_NOT_FOUND, name);
            return Command.SINGLE_SUCCESS;
        }
        City city = found.get();
        String none = Chat.plain(player, LangPaths.Info.NONE);
        List<Warp> warps = index.warpsOfCity(city);
        Chat.info(player, LangPaths.Info.CITY_HEADER, city.name(), city.displayName());
        Chat.info(player, LangPaths.Info.AREA, LangUtil.getInstance().area(player, city.area()) + " (" + city.area().code() + ")");
        Chat.info(player, LangPaths.Info.MAIN_WARP, index.mainWarp(city).map(Warp::name).orElse(none));
        Chat.info(player, LangPaths.Info.WARPS, warps.isEmpty() ? none : String.join(", ", warps.stream().map(Warp::name).toList()));
        Chat.info(player, LangPaths.Info.ITEM, city.item() == null ? none : city.item());
        return Command.SINGLE_SUCCESS;
    }

    // ---------------------------------------------------------------- misc

    private int reload(CommandContext<CommandSourceStack> ctx) {
        Player player = Args.player(ctx);
        try {
            ConfigUtil.reload();
            Chat.info(player, LangPaths.Message.CONFIG_RELOADED);
        } catch (ConfigurateException e) {
            plugin.getComponentLogger().error("Failed to reload the configuration", e);
            Chat.alert(player, LangPaths.Message.CONFIG_RELOAD_FAILED);
        }
        return Command.SINGLE_SUCCESS;
    }

    private int resync(CommandContext<CommandSourceStack> ctx) {
        Player player = Args.player(ctx);
        // An unknown version makes the proxy send its current snapshot
        messenger.send(player, Labels.PLAYER_READY, out -> out.writeLong(-1));
        Chat.info(player, LangPaths.Message.RESYNC_REQUESTED);
        return Command.SINGLE_SUCCESS;
    }

    private static int invalidArea(CommandContext<CommandSourceStack> ctx) {
        Chat.result(Args.player(ctx), ResultCode.INVALID_AREA, Args.rawArea(ctx));
        return Command.SINGLE_SUCCESS;
    }

    private static String item(String value) {
        return value.trim().equalsIgnoreCase(DEFAULT_ITEM) ? "" : value.trim();
    }

    private static String format(double value) {
        return String.format(java.util.Locale.ROOT, "%.1f", value);
    }

    @Override
    public String description() {
        return "Manages warps and cities.";
    }

    @Override
    public String permission() {
        return PERMISSION_PREFIX + "visit.admin";
    }
}
