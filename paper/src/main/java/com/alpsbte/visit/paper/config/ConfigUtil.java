package com.alpsbte.visit.paper.config;

import com.alpsbte.visit.paper.AlpsVisit;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.yaml.NodeStyle;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Loads {@code config.yml} and {@code items.yml} with Configurate.
 */
public final class ConfigUtil {
    private ConfigUtil() {}

    private static volatile MainConfig mainConfig;
    private static volatile ItemsConfig itemsConfig;

    public static void init() throws ConfigurateException {
        reload();
    }

    public static void reload() throws ConfigurateException {
        MainConfig main = load("config.yml", MainConfig.class);
        ItemsConfig items = load("items.yml", ItemsConfig.class);
        if (items.menu() == null || items.defaults() == null) throw new ConfigurateException("items.yml is missing the menu or defaults section");
        mainConfig = main;
        itemsConfig = items;
    }

    public static @NotNull MainConfig main() {
        return mainConfig;
    }

    public static @NotNull ItemsConfig items() {
        return itemsConfig;
    }

    private static <T> @NotNull T load(@NotNull String fileName, @NotNull Class<T> type) throws ConfigurateException {
        AlpsVisit plugin = AlpsVisit.getPlugin();
        Path file = plugin.getDataPath().resolve(fileName);
        if (Files.notExists(file)) plugin.saveResource(fileName, false);

        YamlConfigurationLoader loader = YamlConfigurationLoader.builder()
                .path(file)
                .nodeStyle(NodeStyle.BLOCK)
                .build();
        T config = loader.load().get(type);
        if (config == null) throw new ConfigurateException("Could not read " + fileName);
        return config;
    }
}
