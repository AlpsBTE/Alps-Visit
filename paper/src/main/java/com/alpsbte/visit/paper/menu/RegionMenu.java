package com.alpsbte.visit.paper.menu;

import com.alpsbte.visit.common.model.Area;
import com.alpsbte.visit.common.model.Country;
import com.alpsbte.visit.common.model.Region;
import com.alpsbte.visit.common.model.WarpIndex;
import com.alpsbte.visit.paper.config.ConfigUtil;
import com.alpsbte.visit.paper.lang.LangPaths;
import com.alpsbte.visit.paper.lang.LangUtil;
import com.alpsbte.visit.paper.service.HomeService;
import com.alpsbte.visit.paper.service.WarpService;
import com.alpsbte.visit.paper.util.Chat;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.ipvp.canvas.ClickInformation;
import org.jetbrains.annotations.NotNull;

import java.util.Comparator;
import java.util.List;

/**
 * Lists the states (Austria) or cantons (Switzerland) of a country, sorted by their translated name.
 */
public final class RegionMenu extends AbstractPaginatedMenu<Region> {
    private final WarpService warpService;
    private final HomeService homeService;
    private final Country country;

    public RegionMenu(@NotNull Player player, @NotNull WarpService warpService, @NotNull HomeService homeService, @NotNull Country country) {
        super(player, MenuBackground.LIST, Chat.translate(player, LangPaths.MenuTitle.COUNTRY, LangUtil.getInstance().country(player, country)));
        this.warpService = warpService;
        this.homeService = homeService;
        this.country = country;
    }

    @Override
    protected @NotNull List<Region> entries() {
        WarpIndex index = warpService.cache().index();
        boolean hideEmpty = ConfigUtil.main().menu().hideEmptyRegions();
        return country.regions().stream()
                .filter(region -> !hideEmpty || index.warpCount(Area.of(region)) > 0)
                .sorted(Comparator.comparing(region -> LangUtil.getInstance().region(player, region)))
                .toList();
    }

    @Override
    protected void renderHeader() {
        set(4, MenuItems.country(player, country, warpService.cache().index().warpCount(country)), (Runnable) null);
        randomWarpButton(MenuItems.randomWarp(player, LangUtil.getInstance().country(player, country)), warpService,
                () -> warpService.cache().index().warpsIn(country));
    }

    @Override
    protected @NotNull ItemStack item(@NotNull Region region) {
        return MenuItems.region(player, region, warpService.cache().index().warpCount(Area.of(region)));
    }

    @Override
    protected void onClick(@NotNull Region region, @NotNull ClickInformation click) {
        new WarpListMenu(player, warpService, homeService, Area.of(region)).open();
    }

    @Override
    protected AbstractMenu backMenu() {
        return new MainMenu(player, warpService, homeService);
    }
}
