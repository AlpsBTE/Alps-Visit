package com.alpsbte.visit.paper.menu;

import com.alpsbte.visit.paper.config.ConfigUtil;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import static net.kyori.adventure.text.Component.text;
import static net.kyori.adventure.text.format.NamedTextColor.WHITE;

/**
 * Menu backgrounds of the Alps-Resourcepack. Each one is a bitmap glyph in the pack's default font
 * ({@code textures/custom/ui/menus/}) that covers the upper part of the chest window; it is drawn as part of the
 * title, below the items. Only used when {@code menu.custom-background} is enabled in the config.
 */
public enum MenuBackground {
    /** {@link MainMenu}: a plain header and footer with the three country frames in between. */
    MAIN(''),
    /** All paginated menus: a plain header and footer with the 4x9 entry grid in between. */
    LIST('');

    /** Negative space of the pack's font: moves the glyph from the title position (x = 8) to the window's left edge. */
    private static final String SHIFT_TO_EDGE = ""; // -8
    /** The glyphs are 176 px wide and advance 177 px; this moves back to the title position: -169 px. */
    private static final String SHIFT_BACK = ""; // -128 -32 -8 -1

    private final char glyph;

    MenuBackground(char glyph) {
        this.glyph = glyph;
    }

    /**
     * @return the title with the background glyph in front of it, or the title unchanged when custom backgrounds
     * are turned off
     */
    public @NotNull Component apply(@NotNull Component title) {
        if (!enabled()) return title;
        // The glyph is tinted by the text color, so it has to be white. The title stays a sibling without a color,
        // so it keeps the default title color.
        return Component.text()
                .append(text(SHIFT_TO_EDGE + glyph + SHIFT_BACK, WHITE))
                .append(title)
                .build();
    }

    public static boolean enabled() {
        return ConfigUtil.main().menu().customBackground();
    }
}
