package com.alpsbte.visit.velocity.database;

import com.alpsbte.alpslib.io.database.SqlHelper;
import com.alpsbte.visit.common.model.Home;
import com.alpsbte.visit.common.model.WarpLocation;
import org.jetbrains.annotations.NotNull;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Persistence of player homes. Home names are unique per player, case-insensitive (by collation).
 */
public final class HomeRepository {
    private static final String SELECT_HOMES = "SELECT name, server, world, x, y, z, yaw, pitch FROM visit_home WHERE uuid = ? ORDER BY name";
    private static final String UPSERT_HOME = "INSERT INTO visit_home (uuid, name, server, world, x, y, z, yaw, pitch) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE name = VALUES(name), server = VALUES(server), world = VALUES(world), x = VALUES(x), y = VALUES(y), z = VALUES(z), "
            + "yaw = VALUES(yaw), pitch = VALUES(pitch)";
    private static final String DELETE_HOME = "DELETE FROM visit_home WHERE uuid = ? AND name = ?";

    public @NotNull List<Home> load(@NotNull UUID owner) throws SQLException {
        return SqlHelper.runQuery(SELECT_HOMES, ps -> {
            ps.setString(1, owner.toString());
            List<Home> homes = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    homes.add(new Home(owner, rs.getString("name"), new WarpLocation(rs.getString("server"), rs.getString("world"),
                            rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z"), rs.getFloat("yaw"), rs.getFloat("pitch"))));
                }
            }
            return homes;
        });
    }

    public void save(@NotNull Home home) throws SQLException {
        WarpLocation loc = home.location();
        SqlHelper.runStatement(UPSERT_HOME, ps -> {
            ps.setString(1, home.owner().toString());
            ps.setString(2, home.name());
            ps.setString(3, loc.server());
            ps.setString(4, loc.world());
            ps.setDouble(5, loc.x());
            ps.setDouble(6, loc.y());
            ps.setDouble(7, loc.z());
            ps.setFloat(8, loc.yaw());
            ps.setFloat(9, loc.pitch());
        });
    }

    public void delete(@NotNull UUID owner, @NotNull String name) throws SQLException {
        SqlHelper.runStatement(DELETE_HOME, ps -> {
            ps.setString(1, owner.toString());
            ps.setString(2, name);
        });
    }
}
