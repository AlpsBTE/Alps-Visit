package com.alpsbte.visit.paper.menu;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.ipvp.canvas.ClickInformation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A 6-row menu with a header row, four rows of entries and a page row:
 * <pre>
 *  row 0   random warp (0) · back (1, or 0 in menus without random warp) · optional header item (4) · close (8)
 *  row 1-4 entries, 36 per page
 *  row 5   previous page (45) · next page (53), only shown when there is such a page
 * </pre>
 */
public abstract class AbstractPaginatedMenu<T> extends AbstractMenu {
    protected static final int ROWS = 6;
    protected static final int FIRST_ENTRY_SLOT = 9;
    protected static final int ENTRIES_PER_PAGE = 36;
    private static final int SLOT_BACK = 1;
    private static final int SLOT_BACK_ALONE = 0;
    private static final int SLOT_CLOSE = 8;
    private static final int SLOT_PREVIOUS = 45;
    private static final int SLOT_NEXT = 53;
    private static final int SLOT_EMPTY = 22;

    private int page;
    private List<T> entries = List.of();

    protected AbstractPaginatedMenu(@NotNull Player player, @NotNull MenuBackground background, @NotNull Component title) {
        super(player, ROWS, background, title);
    }

    /**
     * @return all entries, in display order
     */
    protected abstract @NotNull List<T> entries();

    protected abstract @NotNull ItemStack item(@NotNull T entry);

    protected abstract void onClick(@NotNull T entry, @NotNull ClickInformation click);

    /**
     * @return the menu opened by the back button, or null to show no back button
     */
    protected @Nullable AbstractMenu backMenu() {
        return null;
    }

    /**
     * @return false for menus without a random warp button, which then show the back button in the top-left corner
     */
    protected boolean hasRandomWarp() {
        return true;
    }

    /**
     * Places items in the header row after the border has been drawn: the random warp button (slot 0,
     * see {@link #randomWarpButton}) and an item describing the menu (slot 4).
     */
    protected void renderHeader() {}

    /**
     * @return the item shown when there are no entries
     */
    protected @NotNull ItemStack emptyItem() {
        return MenuItems.placeholder(player, com.alpsbte.visit.paper.lang.LangPaths.MenuItem.NO_ENTRIES, null);
    }

    @Override
    protected final void render() {
        entries = entries();
        int pages = Math.max(1, (entries.size() + ENTRIES_PER_PAGE - 1) / ENTRIES_PER_PAGE);
        page = Math.clamp(page, 0, pages - 1);

        borderRow(0);
        renderHeader();
        AbstractMenu back = backMenu();
        if (back != null) set(hasRandomWarp() ? SLOT_BACK : SLOT_BACK_ALONE, MenuItems.back(player), back::open);
        set(SLOT_CLOSE, MenuItems.close(player), this::close);
        for (int i = FIRST_ENTRY_SLOT; i < FIRST_ENTRY_SLOT + ENTRIES_PER_PAGE; i++) menu().getSlot(i).setItem((ItemStack) null);
        for (int i = FIRST_ENTRY_SLOT; i < FIRST_ENTRY_SLOT + ENTRIES_PER_PAGE; i++) menu().getSlot(i).setClickHandler((p, info) -> {});

        int from = page * ENTRIES_PER_PAGE;
        List<T> pageEntries = entries.subList(Math.min(from, entries.size()), Math.min(from + ENTRIES_PER_PAGE, entries.size()));
        for (int i = 0; i < pageEntries.size(); i++) {
            T entry = pageEntries.get(i);
            set(FIRST_ENTRY_SLOT + i, item(entry), (p, info) -> onClick(entry, info));
        }
        if (entries.isEmpty()) set(SLOT_EMPTY, emptyItem(), (Runnable) null);

        borderRow(5);
        if (page > 0) set(SLOT_PREVIOUS, MenuItems.previousPage(player), () -> showPage(page - 1));
        if (page < pages - 1) set(SLOT_NEXT, MenuItems.nextPage(player), () -> showPage(page + 1));
    }

    private void showPage(int newPage) {
        page = newPage;
        render();
    }

    /**
     * Re-reads the entries and redraws the current page.
     */
    protected void refresh() {
        render();
    }
}
