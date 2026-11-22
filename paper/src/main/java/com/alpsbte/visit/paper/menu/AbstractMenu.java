package com.alpsbte.visit.paper.menu;

import com.alpsbte.visit.common.model.Warp;
import com.alpsbte.visit.paper.config.ConfigUtil;
import com.alpsbte.visit.paper.lang.LangPaths;
import com.alpsbte.visit.paper.service.WarpService;
import com.alpsbte.visit.paper.util.Chat;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.ipvp.canvas.Menu;
import org.ipvp.canvas.slot.Slot;
import org.ipvp.canvas.type.ChestMenu;
import org.ipvp.canvas.type.MenuHolder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * Base of all Alps-Visit menus. All data is available locally, so menus are rendered synchronously.
 */
public abstract class AbstractMenu {
    /**
     * Every warp menu shows its random warp button in the top-left corner.
     */
    protected static final int SLOT_RANDOM = 0;

    protected final Player player;
    private final Menu menu;

    /**
     * @param background the resource pack background drawn behind this menu, see {@link MenuBackground}
     */
    protected AbstractMenu(@NotNull Player player, int rows, @NotNull MenuBackground background, @NotNull Component title) {
        this.player = player;
        // No redraw: a reused window would keep the previous menu's title, and titles can't be changed reliably
        this.menu = ChestMenu.builder(rows).title(background.apply(title)).redraw(false).build();
    }

    /**
     * Places all items and click handlers.
     */
    protected abstract void render();

    public void open() {
        render();
        // When another canvas menu is open, canvas closes its window before opening this one, and the client
        // centers the cursor whenever a window closes. Opening a window through Paper replaces the current one
        // without closing it on the client, so switch to a plain placeholder window first: canvas then opens
        // this menu straight over it and the cursor stays where it was.
        if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof MenuHolder) {
            player.openInventory(Bukkit.createInventory(null, menu.getDimensions().getArea()));
        }
        menu.open(player);
    }

    public void close() {
        player.closeInventory();
    }

    protected @NotNull Menu menu() {
        return menu;
    }

    protected int rows() {
        return menu.getDimensions().getRows();
    }

    protected void set(int slot, @NotNull ItemStack item, @Nullable Runnable onClick) {
        Slot s = menu.getSlot(slot);
        s.setItem(item);
        s.setClickHandler(onClick == null ? (p, info) -> {} : (p, info) -> onClick.run());
    }

    protected void set(int slot, @NotNull ItemStack item, @NotNull Slot.ClickHandler handler) {
        Slot s = menu.getSlot(slot);
        s.setItem(item);
        s.setClickHandler(handler);
    }

    /**
     * Places the random warp button in the top-left corner. It picks from the warps the menu is about (its scope),
     * which are read when it is clicked.
     */
    protected void randomWarpButton(@NotNull ItemStack item, @NotNull WarpService warpService, @NotNull Supplier<List<Warp>> scope) {
        set(SLOT_RANDOM, item, () -> {
            List<Warp> warps = scope.get();
            if (warps.isEmpty()) {
                Chat.alert(player, LangPaths.Message.NO_WARPS_HERE);
                return;
            }
            close();
            warpService.teleport(player, warps.get(ThreadLocalRandom.current().nextInt(warps.size())));
        });
    }

    /**
     * Fills the given row with the border item, or clears it when the border or a custom background is turned on.
     * Buttons are placed on top of it afterwards.
     */
    protected void borderRow(int row) {
        // A custom background draws its own frame, so the border would only cover it
        ItemStack border = ConfigUtil.main().menu().border() && !MenuBackground.enabled() ? MenuItems.border() : null;
        for (int i = row * 9; i < row * 9 + 9; i++) {
            Slot slot = menu.getSlot(i);
            slot.setItem(border);
            slot.setClickHandler((p, info) -> {});
        }
    }
}
