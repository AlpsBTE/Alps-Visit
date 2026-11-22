package com.alpsbte.visit.paper.menu;

import com.alpsbte.visit.common.model.Area;
import com.alpsbte.visit.common.model.Country;
import com.alpsbte.visit.common.model.WarpIndex;
import com.alpsbte.visit.paper.lang.LangPaths;
import com.alpsbte.visit.paper.service.HomeService;
import com.alpsbte.visit.paper.service.WarpService;
import com.alpsbte.visit.paper.util.Chat;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Entry point of the warp menu: one big 3x3 button per country.
 * <pre>
 *  row 0   random warp (0) · close (8)
 *  row 1-3 [ AT ][ CH ][ LI ]   each 3x3: the large country item in the center, the filler around it
 *  row 4   border · homes (40)
 * </pre>
 */
public final class MainMenu extends AbstractMenu {
    private static final int[] COUNTRY_COLUMNS = {0, 3, 6};

    private final WarpService warpService;
    private final HomeService homeService;

    public MainMenu(@NotNull Player player, @NotNull WarpService warpService, @NotNull HomeService homeService) {
        super(player, 5, MenuBackground.MAIN, Chat.translate(player, LangPaths.MenuTitle.WARPS));
        this.warpService = warpService;
        this.homeService = homeService;
    }

    @Override
    protected void render() {
        WarpIndex index = warpService.cache().index();
        borderRow(0);
        randomWarpButton(MenuItems.randomWarp(player), warpService, () -> warpService.cache().index().warps());
        set(8, MenuItems.close(player), this::close);

        Country[] countries = Country.values();
        for (int i = 0; i < countries.length; i++) {
            Country country = countries[i];
            int warpCount = index.warpCount(country);
            ItemStack large = MenuItems.countryLarge(player, country, warpCount);
            ItemStack filler = MenuItems.countryFiller(player, country, warpCount);
            int column = COUNTRY_COLUMNS[i];
            for (int row = 1; row <= 3; row++) {
                for (int col = column; col < column + 3; col++) {
                    boolean center = row == 2 && col == column + 1;
                    set(row * 9 + col, center ? large : filler, () -> openCountry(country));
                }
            }
        }

        borderRow(4);
        if (player.hasPermission("alpsbte.home")) set(40, MenuItems.homes(player), () -> HomeMenu.open(player, homeService, this));
    }

    private void openCountry(Country country) {
        if (country.hasRegions()) new RegionMenu(player, warpService, homeService, country).open();
        else new WarpListMenu(player, warpService, homeService, new Area(country, null)).open();
    }
}
