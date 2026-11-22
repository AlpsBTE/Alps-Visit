package com.alpsbte.visit.paper.menu;

import com.alpsbte.visit.common.model.Home;
import com.alpsbte.visit.paper.lang.LangPaths;
import com.alpsbte.visit.paper.service.HomeService;
import com.alpsbte.visit.paper.util.Chat;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.ipvp.canvas.ClickInformation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Lists the player's homes. Left-click teleports, shift + right-click deletes.
 */
public final class HomeMenu extends AbstractPaginatedMenu<Home> {
    private final HomeService homeService;
    private final List<Home> homes;
    private final @Nullable AbstractMenu back;

    private HomeMenu(@NotNull Player player, @NotNull HomeService homeService, @NotNull List<Home> homes, @Nullable AbstractMenu back) {
        super(player, MenuBackground.LIST, Chat.translate(player, LangPaths.MenuTitle.HOMES));
        this.homeService = homeService;
        this.homes = new ArrayList<>(homes);
        this.back = back;
    }

    /**
     * Loads the player's homes from the proxy and opens the menu.
     *
     * @param back the menu the back button returns to, or null for none
     */
    public static void open(@NotNull Player player, @NotNull HomeService homeService, @Nullable AbstractMenu back) {
        homeService.list(player, homes -> new HomeMenu(player, homeService, homes, back).open());
    }

    @Override
    protected @NotNull List<Home> entries() {
        return homes;
    }

    @Override
    protected @NotNull ItemStack item(@NotNull Home home) {
        return MenuItems.home(player, home);
    }

    @Override
    protected @NotNull ItemStack emptyItem() {
        return MenuItems.placeholder(player, LangPaths.MenuItem.NO_HOMES, LangPaths.MenuItem.NO_HOMES_DESC);
    }

    @Override
    protected void onClick(@NotNull Home home, @NotNull ClickInformation click) {
        if (click.getClickType() == ClickType.SHIFT_RIGHT) {
            homeService.delete(player, home.name(), () -> {
                homes.remove(home);
                refresh();
            });
            return;
        }
        if (click.getClickType().isLeftClick()) {
            close();
            homeService.teleport(player, home.name());
        }
    }

    @Override
    protected boolean hasRandomWarp() {
        return false;
    }

    @Override
    protected AbstractMenu backMenu() {
        return back;
    }
}
