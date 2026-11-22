package com.alpsbte.visit.velocity.data;

import com.alpsbte.visit.common.model.Home;
import com.alpsbte.visit.common.model.WarpLocation;
import com.alpsbte.visit.common.protocol.ResultCode;
import com.alpsbte.visit.common.util.Names;
import com.alpsbte.visit.velocity.database.HomeRepository;
import org.jetbrains.annotations.NotNull;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Homes of online players, loaded from the database on first access and evicted when the player leaves the network.
 */
public final class HomeStore {
    private final HomeRepository repository;
    private final Map<UUID, List<Home>> cache = new ConcurrentHashMap<>();

    public HomeStore(@NotNull HomeRepository repository) {
        this.repository = repository;
    }

    public synchronized @NotNull List<Home> homes(@NotNull UUID owner) throws SQLException {
        List<Home> homes = cache.get(owner);
        if (homes == null) {
            homes = new ArrayList<>(repository.load(owner));
            cache.put(owner, homes);
        }
        return List.copyOf(homes);
    }

    public synchronized @NotNull Optional<Home> find(@NotNull UUID owner, @NotNull String name) throws SQLException {
        String normalized = Names.normalize(name);
        return homes(owner).stream().filter(h -> Names.normalize(h.name()).equals(normalized)).findFirst();
    }

    /**
     * Sets a home. An existing home with the same name is only replaced if {@code overwrite} is set.
     *
     * @param limit maximum number of homes the player may have
     */
    public synchronized @NotNull Outcome set(@NotNull UUID owner, @NotNull String name, @NotNull WarpLocation location, boolean overwrite, int limit) throws SQLException {
        if (!Names.isValid(name)) return Outcome.of(ResultCode.NAME_INVALID, name);

        Optional<Home> existing = find(owner, name);
        if (existing.isPresent() && !overwrite) return Outcome.of(ResultCode.HOME_EXISTS, existing.get().name());
        if (existing.isEmpty() && homes(owner).size() >= limit) return Outcome.of(ResultCode.HOME_LIMIT_REACHED, String.valueOf(limit));

        Home home = new Home(owner, existing.map(Home::name).orElse(name), location);
        repository.save(home);
        List<Home> homes = cache.get(owner);
        existing.ifPresent(homes::remove);
        homes.add(home);
        homes.sort(Comparator.comparing(Home::name, String.CASE_INSENSITIVE_ORDER));
        return Outcome.of(existing.isPresent() ? ResultCode.HOME_UPDATED : ResultCode.HOME_SET, home.name());
    }

    public synchronized @NotNull Outcome delete(@NotNull UUID owner, @NotNull String name) throws SQLException {
        Optional<Home> existing = find(owner, name);
        if (existing.isEmpty()) return Outcome.of(ResultCode.HOME_NOT_FOUND, name);
        repository.delete(owner, existing.get().name());
        cache.get(owner).remove(existing.get());
        return Outcome.of(ResultCode.HOME_DELETED, existing.get().name());
    }

    public void evict(@NotNull UUID owner) {
        cache.remove(owner);
    }
}
