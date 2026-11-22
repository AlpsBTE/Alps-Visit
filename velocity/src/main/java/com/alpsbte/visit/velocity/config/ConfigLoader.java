package com.alpsbte.visit.velocity.config;

import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.yaml.NodeStyle;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

public final class ConfigLoader {
    private ConfigLoader() {}

    /**
     * Loads {@code config.yml} from the data directory, copying the default first if it doesn't exist.
     */
    public static @NotNull ProxyConfig load(@NotNull Path dataDirectory) throws IOException {
        Path file = dataDirectory.resolve("config.yml");
        if (Files.notExists(file)) {
            Files.createDirectories(dataDirectory);
            try (InputStream defaults = ConfigLoader.class.getResourceAsStream("/config.yml")) {
                Files.copy(Objects.requireNonNull(defaults, "default config.yml missing in jar"), file);
            }
        }

        YamlConfigurationLoader loader = YamlConfigurationLoader.builder()
                .path(file)
                .nodeStyle(NodeStyle.BLOCK)
                .build();
        ProxyConfig config = loader.load().get(ProxyConfig.class);
        if (config == null || config.database() == null) throw new ConfigurateException("config.yml is missing the database section");
        return config;
    }
}
