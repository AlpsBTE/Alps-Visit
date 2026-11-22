package com.alpsbte.visit.paper.menu;

import com.alpsbte.visit.common.model.Area;
import com.alpsbte.visit.common.model.City;
import com.alpsbte.visit.common.model.Destination;
import com.alpsbte.visit.common.model.Warp;
import com.alpsbte.visit.paper.lang.LangPaths;
import com.alpsbte.visit.paper.lang.LangUtil;
import com.alpsbte.visit.paper.service.HomeService;
import com.alpsbte.visit.paper.service.WarpService;
import com.alpsbte.visit.paper.util.Chat;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.ipvp.canvas.ClickInformation;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Lists the cities of a region (or of a country without regions) first, then the warps outside of cities,
 * each group alphabetically. Cities use their own item and open a {@link CityMenu}.
 */
public final class WarpListMenu extends AbstractPaginatedMenu<Destination> {
    private final WarpService warpService;
    private final HomeService homeService;
    private final Area area;

    public WarpListMenu(@NotNull Player player, @NotNull WarpService warpService, @NotNull HomeService homeService, @NotNull Area area) {
        super(player, MenuBackground.LIST, Chat.translate(player, LangPaths.MenuTitle.WARP_LIST, LangUtil.getInstance().areaShort(player, area)));
        this.warpService = warpService;
        this.homeService = homeService;
        this.area = area;
    }

    @Override
    protected @NotNull List<Destination> entries() {
        return warpService.cache().index().destinations(area);
    }

    @Override
    protected void renderHeader() {
        int count = warpService.cache().index().warpCount(area);
        ItemStack header = area.region() != null ? MenuItems.region(player, area.region(), count) : MenuItems.country(player, area.country(), count);
        set(4, header, (Runnable) null);
        randomWarpButton(MenuItems.randomWarp(player, LangUtil.getInstance().areaShort(player, area)), warpService,
                () -> warpService.cache().index().warpsIn(area));
    }

    @Override
    protected @NotNull ItemStack item(@NotNull Destination destination) {
        return switch (destination) {
            case Warp warp -> MenuItems.warp(player, warp);
            case City city -> MenuItems.city(player, city, warpService.cache().index().warpsOfCity(city).size());
        };
    }

    @Override
    protected void onClick(@NotNull Destination destination, @NotNull ClickInformation click) {
        switch (destination) {
            case Warp warp -> {
                close();
                warpService.teleport(player, warp);
            }
            case City city -> new CityMenu(player, warpService, homeService, city).open();
        }
    }

    @Override
    protected AbstractMenu backMenu() {
        return area.region() != null
                ? new RegionMenu(player, warpService, homeService, area.country())
                : new MainMenu(player, warpService, homeService);
    }
}
