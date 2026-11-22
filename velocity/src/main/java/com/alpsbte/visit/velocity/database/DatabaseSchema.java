package com.alpsbte.visit.velocity.database;

import com.alpsbte.alpslib.io.database.DatabaseConnection;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

public final class DatabaseSchema {
    private DatabaseSchema() {}

    /**
     * Creates all tables that don't exist yet by running {@code DATABASE.sql}.
     */
    public static void create() throws SQLException, IOException {
        String script = readScript();
        try (Connection con = DatabaseConnection.getConnection(); Statement statement = con.createStatement()) {
            statement.execute(script);
        }
    }

    private static @NotNull String readScript() throws IOException {
        try (InputStream in = DatabaseSchema.class.getResourceAsStream("/DATABASE.sql")) {
            return new String(Objects.requireNonNull(in, "DATABASE.sql missing in jar").readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
