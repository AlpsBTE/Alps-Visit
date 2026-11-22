package com.alpsbte.visit.paper.config;

import com.alpsbte.visit.common.model.Country;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.objectmapping.meta.Setting;

import java.util.Map;

/**
 * {@code items.yml}: the base item (material / head and model) of every menu item.
 * Names and descriptions come from the language files.
 */
@ConfigSerializable
public class ItemsConfig {
    @Setting("menu")
    private MenuItems menu;

    @Setting("countries")
    private CountryItems countries;

    @Setting("regions")
    private Map<String, ItemSection> regions = Map.of();

    @Setting("defaults")
    private DefaultItems defaults;

    @SuppressWarnings("unused")
    @Setting("version")
    private String version;

    public @NotNull MenuItems menu() {return menu;}

    public @NotNull DefaultItems defaults() {return defaults;}

    public @NotNull CountryItems countries() {return countries;}

    public @Nullable ItemSection region(@NotNull String iso) {return regions.get(iso);}

    /**
     * @param material Bukkit material name or {@code head(<id>)}
     * @param modelId  custom model data: a number, a string, or empty for none
     */
    @ConfigSerializable
    public record ItemSection(@Setting("material") String material, @Setting("model-id") String modelId) {
        public static final ItemSection FALLBACK = new ItemSection("BARRIER", "");

        /**
         * @return the model id as Integer if numeric, as String otherwise, or null if empty
         */
        public @Nullable Object modelIdValue() {
            if (modelId == null || modelId.isBlank()) return null;
            try {
                return Integer.parseInt(modelId.trim());
            } catch (NumberFormatException e) {
                return modelId.trim();
            }
        }
    }

    /**
     * The country buttons of the main menu cover 3x3 slots: the large item in the center, the filler around it.
     * The header item is shown at the top of the country's own menu.
     */
    @ConfigSerializable
    public record CountryItems(@Setting("filler") ItemSection filler,
                               @Setting("AT") CountryItem at,
                               @Setting("CH") CountryItem ch,
                               @Setting("LI") CountryItem li) {
        public @Nullable CountryItem of(@NotNull Country country) {
            return switch (country) {
                case AT -> at;
                case CH -> ch;
                case LI -> li;
            };
        }
    }

    @ConfigSerializable
    public record CountryItem(@Setting("large") ItemSection large, @Setting("header") ItemSection header) {}

    @ConfigSerializable
    public record MenuItems(@Setting("border") ItemSection border,
                            @Setting("back") ItemSection back,
                            @Setting("close") ItemSection close,
                            @Setting("next-page") ItemSection nextPage,
                            @Setting("previous-page") ItemSection previousPage,
                            @Setting("random-warp") ItemSection randomWarp,
                            @Setting("homes") ItemSection homes,
                            @Setting("empty") ItemSection empty) {}

    @ConfigSerializable
    public record DefaultItems(@Setting("region") ItemSection region,
                               @Setting("warp") ItemSection warp,
                               @Setting("city") ItemSection city,
                               @Setting("main-warp") ItemSection mainWarp,
                               @Setting("home") ItemSection home) {}
}
