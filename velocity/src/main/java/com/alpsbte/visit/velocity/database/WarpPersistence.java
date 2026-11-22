package com.alpsbte.visit.velocity.database;

import com.alpsbte.visit.common.model.City;
import com.alpsbte.visit.common.model.Warp;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/**
 * Storage of warps, warp aliases and cities.
 */
public interface WarpPersistence {
    record Loaded(@NotNull List<Warp> warps, @NotNull List<City> cities) {}

    @NotNull Loaded loadAll() throws SQLException;

    /**
     * Inserts a new warp. Id and aliases of the given warp are ignored.
     *
     * @return the generated id
     */
    int insertWarp(@NotNull Warp warp, @Nullable UUID createdBy) throws SQLException;

    /**
     * Writes all mutable columns of the given cities and warps atomically. Aliases are not touched.
     */
    void update(@NotNull List<City> cities, @NotNull List<Warp> warps) throws SQLException;

    /**
     * Deletes a warp, its aliases and any main warp references to it.
     */
    void deleteWarp(int warpId) throws SQLException;

    void addAlias(int warpId, @NotNull String alias) throws SQLException;

    void removeAlias(int warpId, @NotNull String alias) throws SQLException;

    /**
     * Inserts a new city. The id of the given city is ignored.
     *
     * @return the generated id
     */
    int insertCity(@NotNull City city) throws SQLException;

    /**
     * Deletes a city. Its warps stay and lose their city.
     */
    void deleteCity(int cityId) throws SQLException;
}
