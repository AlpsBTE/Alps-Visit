package com.alpsbte.visit.paper.data;

import com.alpsbte.visit.common.model.Home;
import com.alpsbte.visit.common.util.Names;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Home names of online players, used for tab completion. The proxy holds the actual homes.
 */
public final class HomeCache {
    private final Map<UUID, List<String>> names = new ConcurrentHashMap<>();

    public @NotNull List<String> names(@NotNull UUID player) {
        return names.getOrDefault(player, List.of());
    }

    public void set(@NotNull UUID player, @NotNull List<Home> homes) {
        names.put(player, homes.stream().map(Home::name).toList());
    }

    public void add(@NotNull UUID player, @NotNull String name) {
        names.compute(player, (uuid, list) -> {
            List<String> updated = new ArrayList<>(list == null ? List.of() : list);
            updated.removeIf(n -> Names.normalize(n).equals(Names.normalize(name)));
            updated.add(name);
            updated.sort(String.CASE_INSENSITIVE_ORDER);
            return List.copyOf(updated);
        });
    }

    public void remove(@NotNull UUID player, @NotNull String name) {
        names.computeIfPresent(player, (uuid, list) -> list.stream().filter(n -> !Names.normalize(n).equals(Names.normalize(name))).toList());
    }

    public void clear(@NotNull UUID player) {
        names.remove(player);
    }
}
