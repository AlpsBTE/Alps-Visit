package com.alpsbte.visit.paper.menu;

import com.alpsbte.visit.common.model.City;
import com.alpsbte.visit.common.model.Warp;
import com.alpsbte.visit.common.model.WarpIndex;
import com.alpsbte.visit.paper.lang.LangPaths;
import com.alpsbte.visit.paper.service.HomeService;
import com.alpsbte.visit.paper.service.WarpService;
import com.alpsbte.visit.paper.util.Chat;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.ipvp.canvas.ClickInformation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Lists the warps of a city. The city's main warp comes first and is highlighted, the others follow alphabetically.
 */
public final class CityMenu extends AbstractPaginatedMenu<Warp> {
    private final WarpService warpService;
    private final HomeService homeService;
    private final City city;
    private @Nullable Integer mainWarpId;

    public CityMenu(@NotNull Player player, @NotNull WarpService warpService, @NotNull HomeService homeService, @NotNull City city) {
        super(player, MenuBackground.LIST, Chat.translate(player, LangPaths.MenuTitle.CITY, city.displayName()));
        this.warpService = warpService;
        this.homeService = homeService;
        this.city = city;
    }

    @Override
    protected void renderHeader() {
        set(4, MenuItems.cityHeader(player, city, warpService.cache().index().warpsOfCity(city).size()), (Runnable) null);
        randomWarpButton(MenuItems.randomWarp(player, city.displayName()), warpService, () -> warpService.cache().index().warpsOfCity(city));
    }

    @Override
    protected @NotNull List<Warp> entries() {
        WarpIndex index = warpService.cache().index();
        mainWarpId = index.mainWarp(city).map(Warp::id).orElse(null);
        // warpsOfCity already puts the main warp first
        return index.warpsOfCity(city);
    }

    @Override
    protected @NotNull ItemStack item(@NotNull Warp warp) {
        return mainWarpId != null && warp.id() == mainWarpId ? MenuItems.mainWarp(player, warp, city) : MenuItems.warp(player, warp);
    }

    @Override
    protected void onClick(@NotNull Warp warp, @NotNull ClickInformation click) {
        close();
        warpService.teleport(player, warp);
    }

    @Override
    protected AbstractMenu backMenu() {
        return new WarpListMenu(player, warpService, homeService, city.area());
    }
}
