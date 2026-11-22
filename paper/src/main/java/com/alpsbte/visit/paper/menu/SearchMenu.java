package com.alpsbte.visit.paper.menu;

import com.alpsbte.visit.common.model.City;
import com.alpsbte.visit.common.model.Destination;
import com.alpsbte.visit.common.model.Warp;
import com.alpsbte.visit.paper.lang.LangPaths;
import com.alpsbte.visit.paper.service.HomeService;
import com.alpsbte.visit.paper.service.WarpService;
import com.alpsbte.visit.paper.util.Chat;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.ipvp.canvas.ClickInformation;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Shows the warps and cities matching a /warp query that didn't match a warp or city exactly.
 */
public final class SearchMenu extends AbstractPaginatedMenu<Destination> {
    private final WarpService warpService;
    private final HomeService homeService;
    private final List<Destination> results;

    public SearchMenu(@NotNull Player player, @NotNull WarpService warpService, @NotNull HomeService homeService,
                      @NotNull String query, @NotNull List<Destination> results) {
        super(player, MenuBackground.LIST, Chat.translate(player, LangPaths.MenuTitle.SEARCH, query));
        this.warpService = warpService;
        this.homeService = homeService;
        this.results = results;
    }

    @Override
    protected void renderHeader() {
        randomWarpButton(MenuItems.randomSearchWarp(player), warpService, () -> warpService.cache().index().warpsOf(results));
    }

    @Override
    protected @NotNull List<Destination> entries() {
        return results;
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
        return new MainMenu(player, warpService, homeService);
    }
}
