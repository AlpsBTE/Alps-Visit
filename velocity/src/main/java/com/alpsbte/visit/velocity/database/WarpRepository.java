package com.alpsbte.visit.velocity.database;

import com.alpsbte.alpslib.io.database.DatabaseConnection;
import com.alpsbte.alpslib.io.database.SqlHelper;
import com.alpsbte.visit.common.model.Area;
import com.alpsbte.visit.common.model.City;
import com.alpsbte.visit.common.model.Country;
import com.alpsbte.visit.common.model.Region;
import com.alpsbte.visit.common.model.Warp;
import com.alpsbte.visit.common.model.WarpLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Persistence of warps, warp aliases and cities.
 */
public final class WarpRepository implements WarpPersistence {
    private static final String SELECT_CITIES = "SELECT id, name, display_name, country, region, main_warp_id, item FROM visit_city";
    private static final String SELECT_WARPS = "SELECT id, name, display_name, country, region, city_id, server, world, x, y, z, yaw, pitch, item FROM visit_warp";
    private static final String SELECT_ALIASES = "SELECT alias, warp_id FROM visit_warp_alias ORDER BY alias";

    private static final String INSERT_WARP = "INSERT INTO visit_warp (name, display_name, country, region, city_id, server, world, x, y, z, yaw, pitch, item, created_by) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String UPDATE_WARP = "UPDATE visit_warp SET name = ?, display_name = ?, country = ?, region = ?, city_id = ?, server = ?, world = ?, "
            + "x = ?, y = ?, z = ?, yaw = ?, pitch = ?, item = ? WHERE id = ?";
    private static final String DELETE_WARP = "DELETE FROM visit_warp WHERE id = ?";
    private static final String UNSET_MAIN_WARP = "UPDATE visit_city SET main_warp_id = NULL WHERE main_warp_id = ?";

    private static final String INSERT_ALIAS = "INSERT INTO visit_warp_alias (alias, warp_id) VALUES (?, ?)";
    private static final String DELETE_ALIAS = "DELETE FROM visit_warp_alias WHERE alias = ? AND warp_id = ?";

    private static final String INSERT_CITY = "INSERT INTO visit_city (name, display_name, country, region, main_warp_id, item) VALUES (?, ?, ?, ?, ?, ?)";
    private static final String UPDATE_CITY = "UPDATE visit_city SET name = ?, display_name = ?, country = ?, region = ?, main_warp_id = ?, item = ? WHERE id = ?";
    private static final String DELETE_CITY = "DELETE FROM visit_city WHERE id = ?";

    private final Logger logger;

    public WarpRepository(@NotNull Logger logger) {
        this.logger = logger;
    }

    @Override
    public @NotNull Loaded loadAll() throws SQLException {
        List<City> cities = SqlHelper.runQuery(SELECT_CITIES, ps -> {
            List<City> result = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Area area = readArea(rs, "city " + rs.getString("name"));
                    if (area == null) continue;
                    result.add(new City(rs.getInt("id"), rs.getString("name"), rs.getString("display_name"), area,
                            nullableInt(rs, "main_warp_id"), rs.getString("item")));
                }
            }
            return result;
        });

        Map<Integer, List<String>> aliases = SqlHelper.runQuery(SELECT_ALIASES, ps -> {
            Map<Integer, List<String>> result = new HashMap<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.computeIfAbsent(rs.getInt("warp_id"), id -> new ArrayList<>()).add(rs.getString("alias"));
            }
            return result;
        });

        List<Warp> warps = SqlHelper.runQuery(SELECT_WARPS, ps -> {
            List<Warp> result = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    Area area = readArea(rs, "warp " + rs.getString("name"));
                    if (area == null) continue;
                    WarpLocation location = new WarpLocation(rs.getString("server"), rs.getString("world"),
                            rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z"), rs.getFloat("yaw"), rs.getFloat("pitch"));
                    result.add(new Warp(id, rs.getString("name"), rs.getString("display_name"), aliases.getOrDefault(id, List.of()),
                            area, nullableInt(rs, "city_id"), location, rs.getString("item")));
                }
            }
            return result;
        });

        return new Loaded(warps, cities);
    }

    /**
     * Inserts a new warp. Id and aliases of the given warp are ignored.
     *
     * @return the generated id
     */
    @Override
    public int insertWarp(@NotNull Warp warp, @Nullable UUID createdBy) throws SQLException {
        return SqlHelper.runInsertQuery(INSERT_WARP, ps -> {
            int i = bindWarp(ps, warp);
            ps.setString(i, createdBy == null ? null : createdBy.toString());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("No id generated for warp " + warp.name());
                return keys.getInt(1);
            }
        });
    }

    /**
     * Writes all mutable columns of the given cities and warps in one transaction. Aliases are not touched.
     */
    @Override
    public void update(@NotNull List<City> cities, @NotNull List<Warp> warps) throws SQLException {
        if (cities.isEmpty() && warps.isEmpty()) return;
        inTransaction(con -> {
            for (City city : cities) {
                SqlHelper.runQuery(UPDATE_CITY, con, ps -> {
                    int i = bindCity(ps, city);
                    ps.setInt(i, city.id());
                    return ps.executeUpdate();
                });
            }
            for (Warp warp : warps) {
                SqlHelper.runQuery(UPDATE_WARP, con, ps -> {
                    int i = bindWarp(ps, warp);
                    ps.setInt(i, warp.id());
                    return ps.executeUpdate();
                });
            }
        });
    }

    @Override
    public void deleteWarp(int warpId) throws SQLException {
        inTransaction(con -> {
            SqlHelper.runQuery(UNSET_MAIN_WARP, con, ps -> {
                ps.setInt(1, warpId);
                return ps.executeUpdate();
            });
            SqlHelper.runQuery(DELETE_WARP, con, ps -> {
                ps.setInt(1, warpId);
                return ps.executeUpdate();
            });
        });
    }

    @Override
    public void addAlias(int warpId, @NotNull String alias) throws SQLException {
        SqlHelper.runStatement(INSERT_ALIAS, ps -> {
            ps.setString(1, alias);
            ps.setInt(2, warpId);
        });
    }

    @Override
    public void removeAlias(int warpId, @NotNull String alias) throws SQLException {
        SqlHelper.runStatement(DELETE_ALIAS, ps -> {
            ps.setString(1, alias);
            ps.setInt(2, warpId);
        });
    }

    /**
     * Inserts a new city. The id of the given city is ignored.
     *
     * @return the generated id
     */
    @Override
    public int insertCity(@NotNull City city) throws SQLException {
        return SqlHelper.runInsertQuery(INSERT_CITY, ps -> {
            bindCity(ps, city);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("No id generated for city " + city.name());
                return keys.getInt(1);
            }
        });
    }

    /**
     * Deletes a city. Its warps stay and lose their city (foreign key ON DELETE SET NULL).
     */
    @Override
    public void deleteCity(int cityId) throws SQLException {
        SqlHelper.runStatement(DELETE_CITY, ps -> ps.setInt(1, cityId));
    }

    /**
     * @return the index of the next parameter
     */
    private static int bindWarp(PreparedStatement ps, Warp warp) throws SQLException {
        WarpLocation loc = warp.location();
        ps.setString(1, warp.name());
        ps.setString(2, warp.displayName());
        ps.setString(3, warp.country().code());
        ps.setString(4, warp.region() == null ? null : warp.region().iso());
        setNullableInt(ps, 5, warp.cityId());
        ps.setString(6, loc.server());
        ps.setString(7, loc.world());
        ps.setDouble(8, loc.x());
        ps.setDouble(9, loc.y());
        ps.setDouble(10, loc.z());
        ps.setFloat(11, loc.yaw());
        ps.setFloat(12, loc.pitch());
        ps.setString(13, warp.item());
        return 14;
    }

    /**
     * @return the index of the next parameter
     */
    private static int bindCity(PreparedStatement ps, City city) throws SQLException {
        ps.setString(1, city.name());
        ps.setString(2, city.displayName());
        ps.setString(3, city.country().code());
        ps.setString(4, city.region() == null ? null : city.region().iso());
        setNullableInt(ps, 5, city.mainWarpId());
        ps.setString(6, city.item());
        return 7;
    }

    private @Nullable Area readArea(ResultSet rs, String what) throws SQLException {
        Country country = Country.parse(rs.getString("country"));
        String regionCode = rs.getString("region");
        Region region = Region.fromIso(regionCode);
        try {
            if (country == null) throw new IllegalArgumentException("unknown country " + rs.getString("country"));
            return new Area(country, region);
        } catch (IllegalArgumentException e) {
            logger.warn("Skipping {} with invalid country/region ({}): {}", what, regionCode, e.getMessage());
            return null;
        }
    }

    private static @Nullable Integer nullableInt(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    private static void setNullableInt(PreparedStatement ps, int index, @Nullable Integer value) throws SQLException {
        if (value == null) ps.setNull(index, Types.INTEGER);
        else ps.setInt(index, value);
    }

    @FunctionalInterface
    private interface TransactionBody {
        void run(Connection con) throws SQLException;
    }

    private static void inTransaction(TransactionBody body) throws SQLException {
        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                body.run(con);
                con.commit();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }
}
