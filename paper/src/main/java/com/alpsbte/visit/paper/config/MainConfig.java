package com.alpsbte.visit.paper.config;

import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.objectmapping.meta.Setting;

import java.util.List;

@ConfigSerializable
public class MainConfig {
    @Setting("chat")
    private ChatSection chat = new ChatSection("", "");

    @Setting("teleport")
    private TeleportSection teleport = new TeleportSection("minecraft:entity.enderman.teleport", 1f, 1f,
            new TitleSection(true, 10, 50, 20, true));

    @Setting("homes")
    private HomesSection homes = new HomesSection();

    @Setting("menu")
    private MenuSection menu = new MenuSection();

    @Setting("confirm-seconds")
    private int confirmSeconds = 15;

    @SuppressWarnings("unused")
    @Setting("version")
    private String version;

    public ChatSection chat() {return chat;}

    public TeleportSection teleport() {return teleport;}

    public HomesSection homes() {return homes;}

    public MenuSection menu() {return menu;}

    public int confirmSeconds() {return Math.max(1, confirmSeconds);}

    @ConfigSerializable
    public record ChatSection(@Setting("info-prefix") String infoPrefix,
                              @Setting("alert-prefix") String alertPrefix) {}

    @ConfigSerializable
    public record TeleportSection(@Setting("sound") String sound,
                                  @Setting("volume") float volume,
                                  @Setting("pitch") float pitch,
                                  @Setting("title") TitleSection title) {}

    @ConfigSerializable
    public record TitleSection(@Setting("enabled") boolean enabled,
                               @Setting("fade-in-ticks") int fadeInTicks,
                               @Setting("stay-ticks") int stayTicks,
                               @Setting("fade-out-ticks") int fadeOutTicks,
                               @Setting("small-caps-subtitle") boolean smallCapsSubtitle) {}

    /**
     * A class instead of a record, so that options missing from an older config.yml keep their defaults.
     */
    @ConfigSerializable
    public static class HomesSection {
        public static final String ALL_WORLDS = "*";

        @Setting("max-homes")
        private int maxHomes = 5;

        @Setting("allowed-worlds")
        private List<String> allowedWorlds = List.of(ALL_WORLDS);

        public int maxHomes() {return maxHomes;}

        /**
         * @return whether players can set homes in the given world of this server
         */
        public boolean allowsWorld(@NotNull String world) {
            return allowedWorlds != null && allowedWorlds.stream().anyMatch(w -> w.equals(ALL_WORLDS) || w.equalsIgnoreCase(world));
        }
    }

    /**
     * A class instead of a record, so that options missing from an older config.yml keep their defaults.
     */
    @ConfigSerializable
    public static class MenuSection {
        @Setting("hide-empty-regions")
        private boolean hideEmptyRegions = false;

        @Setting("border")
        private boolean border = true;

        @Setting("custom-background")
        private boolean customBackground = false;

        public boolean hideEmptyRegions() {return hideEmptyRegions;}

        public boolean border() {return border;}

        public boolean customBackground() {return customBackground;}
    }
}
