package com.alpsbte.visit.paper.menu;

import com.alpsbte.alpslib.utils.item.Item;
import com.alpsbte.alpslib.utils.item.ItemBuilder;
import com.alpsbte.alpslib.utils.item.LoreBuilder;
import com.alpsbte.visit.common.model.City;
import com.alpsbte.visit.common.model.Country;
import com.alpsbte.visit.common.model.Home;
import com.alpsbte.visit.common.model.Region;
import com.alpsbte.visit.common.model.Warp;
import com.alpsbte.visit.paper.AlpsVisit;
import com.alpsbte.visit.paper.config.ConfigUtil;
import com.alpsbte.visit.paper.config.ItemsConfig;
import com.alpsbte.visit.paper.config.ItemsConfig.ItemSection;
import com.alpsbte.visit.paper.lang.LangPaths;
import com.alpsbte.visit.paper.lang.LangUtil;
import com.alpsbte.visit.paper.util.Chat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

import static net.kyori.adventure.text.Component.empty;
import static net.kyori.adventure.text.Component.text;
import static net.kyori.adventure.text.format.NamedTextColor.AQUA;
import static net.kyori.adventure.text.format.NamedTextColor.GOLD;
import static net.kyori.adventure.text.format.NamedTextColor.GRAY;
import static net.kyori.adventure.text.format.NamedTextColor.GREEN;
import static net.kyori.adventure.text.format.NamedTextColor.RED;
import static net.kyori.adventure.text.format.NamedTextColor.YELLOW;
import static net.kyori.adventure.text.format.TextDecoration.BOLD;

/**
 * Builds menu items from {@code items.yml} (base item) and the language files (name and description).
 * Items are resolved from the current config every time, so a reload takes effect immediately.
 */
public final class MenuItems {
    private MenuItems() {}

    // ---------------------------------------------------------------- navigation

    /**
     * The item in the empty slots of the top and bottom rows. It shows no tooltip at all.
     */
    public static @NotNull ItemStack border() {
        ItemStack item = new ItemBuilder(base(items().menu().border())).setName(empty()).build();
        item.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().hideTooltip(true).build());
        return item;
    }

    public static @NotNull ItemStack back(@NotNull Player player) {
        return named(items().menu().back(), text(Chat.plain(player, LangPaths.MenuItem.BACK), GOLD, BOLD));
    }

    public static @NotNull ItemStack close(@NotNull Player player) {
        return named(items().menu().close(), text(Chat.plain(player, LangPaths.MenuItem.CLOSE), RED, BOLD));
    }

    public static @NotNull ItemStack nextPage(@NotNull Player player) {
        return named(items().menu().nextPage(), text(Chat.plain(player, LangPaths.MenuItem.NEXT_PAGE), GOLD, BOLD));
    }

    public static @NotNull ItemStack previousPage(@NotNull Player player) {
        return named(items().menu().previousPage(), text(Chat.plain(player, LangPaths.MenuItem.PREVIOUS_PAGE), GOLD, BOLD));
    }

    /**
     * The random warp button of the main menu, which picks from all warps.
     */
    public static @NotNull ItemStack randomWarp(@NotNull Player player) {
        return randomWarp(player, new LoreBuilder().addLine(Chat.plain(player, LangPaths.MenuItem.RANDOM_WARP_DESC), true));
    }

    /**
     * The random warp button of a submenu, which picks from the warps of the given country, state, canton or city.
     */
    public static @NotNull ItemStack randomWarp(@NotNull Player player, @NotNull String scope) {
        return randomWarp(player, new LoreBuilder()
                .addLine(Chat.plain(player, LangPaths.MenuItem.RANDOM_WARP_DESC_SCOPE), true)
                .addLine(text(scope, GOLD)));
    }

    /**
     * The random warp button of the search results, which picks from the matching warps and cities.
     */
    public static @NotNull ItemStack randomSearchWarp(@NotNull Player player) {
        return randomWarp(player, new LoreBuilder().addLine(Chat.plain(player, LangPaths.MenuItem.RANDOM_WARP_DESC_SEARCH), true));
    }

    private static ItemStack randomWarp(Player player, LoreBuilder lore) {
        return withHiddenDetails(new ItemBuilder(base(items().menu().randomWarp()))
                .setName(text(Chat.plain(player, LangPaths.MenuItem.RANDOM_WARP), AQUA, BOLD))
                .setLore(lore.build())
                .build());
    }

    public static @NotNull ItemStack homes(@NotNull Player player) {
        return withHiddenDetails(new ItemBuilder(base(items().menu().homes()))
                .setName(text(Chat.plain(player, LangPaths.MenuItem.HOMES), AQUA, BOLD))
                .setLore(new LoreBuilder().addLine(Chat.plain(player, LangPaths.MenuItem.HOMES_DESC), true).build())
                .build());
    }

    public static @NotNull ItemStack placeholder(@NotNull Player player, @NotNull String nameKey, @Nullable String descriptionKey) {
        ItemBuilder builder = new ItemBuilder(base(items().menu().empty())).setName(text(Chat.plain(player, nameKey), GRAY));
        if (descriptionKey != null) builder.setLore(new LoreBuilder().addLine(Chat.plain(player, descriptionKey), true).build());
        return withHiddenDetails(builder.build());
    }

    // ---------------------------------------------------------------- warps

    /**
     * The country shown at the top of its own menu.
     */
    public static @NotNull ItemStack country(@NotNull Player player, @NotNull Country country, int warpCount) {
        ItemsConfig.CountryItem items = items().countries().of(country);
        return country(player, country, warpCount, items != null ? items.header() : null);
    }

    /**
     * The center of a country's 3x3 button in the main menu.
     */
    public static @NotNull ItemStack countryLarge(@NotNull Player player, @NotNull Country country, int warpCount) {
        ItemsConfig.CountryItem items = items().countries().of(country);
        return country(player, country, warpCount, items != null ? items.large() : null);
    }

    /**
     * The eight slots around the center of a country's 3x3 button. They show the country's name and open it too,
     * so the whole button behaves the same.
     */
    public static @NotNull ItemStack countryFiller(@NotNull Player player, @NotNull Country country, int warpCount) {
        return country(player, country, warpCount, items().countries().filler());
    }

    private static ItemStack country(Player player, Country country, int warpCount, @Nullable ItemSection section) {
        return withHiddenDetails(new ItemBuilder(base(section != null ? section : items().defaults().region()))
                .setName(text(LangUtil.getInstance().country(player, country), GOLD, BOLD))
                .setLore(new LoreBuilder()
                        .addLine(Chat.plain(player, LangPaths.MenuItem.WARP_COUNT, String.valueOf(warpCount)))
                        .build())
                .build());
    }

    public static @NotNull ItemStack region(@NotNull Player player, @NotNull Region region, int warpCount) {
        ItemSection section = items().region(region.iso());
        return withHiddenDetails(new ItemBuilder(base(section != null ? section : items().defaults().region()))
                .setName(text(LangUtil.getInstance().region(player, region), GOLD, BOLD))
                .setLore(new LoreBuilder()
                        .addLine(Chat.plain(player, LangPaths.MenuItem.WARP_COUNT, String.valueOf(warpCount)))
                        .build())
                .build());
    }

    public static @NotNull ItemStack warp(@NotNull Player player, @NotNull Warp warp) {
        return withHiddenDetails(new ItemBuilder(base(warp.item(), items().defaults().warp()))
                .setName(text(warp.displayName(), AQUA, BOLD))
                .setLore(warpLore(player, warp).build())
                .build());
    }

    /**
     * The main warp of a city, highlighted with a glint and a label.
     */
    public static @NotNull ItemStack mainWarp(@NotNull Player player, @NotNull Warp warp, @NotNull City city) {
        LoreBuilder lore = new LoreBuilder()
                .addLine(text(Chat.plain(player, LangPaths.MenuItem.MAIN_WARP), GOLD))
                .addLine(Chat.plain(player, LangPaths.MenuItem.MAIN_WARP_DESC, city.displayName()), true)
                .emptyLine();
        if (!warp.aliases().isEmpty()) lore.addLine(Chat.plain(player, LangPaths.MenuItem.ALIASES, String.join(", ", warp.aliases())), true);
        lore.addLine(text(Chat.plain(player, LangPaths.MenuItem.CLICK_TO_TELEPORT), YELLOW));
        return withHiddenDetails(new ItemBuilder(base(warp.item(), items().defaults().mainWarp()))
                .setName(text(warp.displayName(), GOLD, BOLD))
                .setLore(lore.build())
                .setEnchanted(true)
                .build());
    }

    /**
     * The city shown in the header of its own menu: just its name and warp count.
     */
    public static @NotNull ItemStack cityHeader(@NotNull Player player, @NotNull City city, int warpCount) {
        return withHiddenDetails(new ItemBuilder(base(city.item(), items().defaults().city()))
                .setName(text(city.displayName(), GOLD, BOLD))
                .setLore(new LoreBuilder()
                        .addLine(Chat.plain(player, LangPaths.MenuItem.WARP_COUNT, String.valueOf(warpCount)))
                        .build())
                .build());
    }

    public static @NotNull ItemStack city(@NotNull Player player, @NotNull City city, int warpCount) {
        return withHiddenDetails(new ItemBuilder(base(city.item(), items().defaults().city()))
                .setName(text(city.displayName(), GREEN, BOLD))
                .setLore(new LoreBuilder()
                        .addLine(Chat.plain(player, LangPaths.MenuItem.CITY) + " · " + LangUtil.getInstance().area(player, city.area()))
                        .addLine(Chat.plain(player, LangPaths.MenuItem.WARP_COUNT, String.valueOf(warpCount)))
                        .emptyLine()
                        .addLine(text(Chat.plain(player, LangPaths.MenuItem.CLICK_TO_OPEN_CITY), YELLOW), true)
                        .build())
                .build());
    }

    // ---------------------------------------------------------------- homes

    public static @NotNull ItemStack home(@NotNull Player player, @NotNull Home home) {
        var loc = home.location();
        return withHiddenDetails(new ItemBuilder(base(items().defaults().home()))
                .setName(text(home.name(), AQUA, BOLD))
                .setLore(new LoreBuilder()
                        .addLine(Chat.plain(player, LangPaths.MenuItem.HOME_LOCATION, loc.world(),
                                String.valueOf((int) Math.floor(loc.x())), String.valueOf((int) Math.floor(loc.y())), String.valueOf((int) Math.floor(loc.z()))))
                        .emptyLine()
                        .addLine(text(Chat.plain(player, LangPaths.MenuItem.HOME_TELEPORT), YELLOW))
                        .addLine(text(Chat.plain(player, LangPaths.MenuItem.HOME_DELETE), RED))
                        .build())
                .build());
    }

    // ---------------------------------------------------------------- helpers

    private static LoreBuilder warpLore(Player player, Warp warp) {
        LoreBuilder lore = new LoreBuilder().addLine(LangUtil.getInstance().area(player, warp.area()));
        if (!warp.aliases().isEmpty()) lore.addLine(Chat.plain(player, LangPaths.MenuItem.ALIASES, String.join(", ", warp.aliases())), true);
        return lore.emptyLine().addLine(text(Chat.plain(player, LangPaths.MenuItem.CLICK_TO_TELEPORT), YELLOW));
    }

    private static ItemStack named(ItemSection section, Component name) {
        return withHiddenDetails(new ItemBuilder(base(section)).setName(name).build());
    }

    /**
     * @param override item string of a warp or city ({@code MATERIAL} or {@code head(<id>)}), or null
     */
    private static ItemStack base(@Nullable String override, @NotNull ItemSection fallback) {
        return override == null ? base(fallback) : base(new ItemSection(override, ""));
    }

    private static ItemStack base(@Nullable ItemSection section) {
        if (section == null || section.material() == null) section = ItemSection.FALLBACK;
        return Item.getConfiguredItem(section.material().trim().toUpperCase(Locale.ROOT).startsWith("HEAD(")
                ? section.material().trim().toLowerCase(Locale.ROOT) : section.material().trim(), section.modelIdValue(), AlpsVisit.getHeadLookupService());
    }

    /**
     * Hides the vanilla tooltip lines of the configured base items (banner patterns, attributes, enchantments, ...),
     * so only our name and lore are shown. Applied last, after the item meta has been written.
     */
    private static ItemStack withHiddenDetails(ItemStack item) {
        item.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().addHiddenComponents(
                DataComponentTypes.ATTRIBUTE_MODIFIERS, DataComponentTypes.ENCHANTMENTS, DataComponentTypes.STORED_ENCHANTMENTS,
                DataComponentTypes.BANNER_PATTERNS, DataComponentTypes.POTION_CONTENTS, DataComponentTypes.DYED_COLOR,
                DataComponentTypes.TRIM, DataComponentTypes.MAP_ID, DataComponentTypes.FIREWORKS,
                DataComponentTypes.FIREWORK_EXPLOSION, DataComponentTypes.JUKEBOX_PLAYABLE, DataComponentTypes.UNBREAKABLE
        ).build());
        return item;
    }

    private static ItemsConfig items() {
        return ConfigUtil.items();
    }
}
