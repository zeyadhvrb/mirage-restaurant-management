package com.restaurant;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.io.InputStream;

public final class Database {
    private static final String DEFAULT_URL = defaultUrl();
    private static volatile boolean initialized;

    private Database() {
    }

    // From VS Code / mvn the database stays next to the project (same as before).
    // When started by the installed (jpackage) app, it goes to the user's home folder,
    // because the install folder (Program Files) is not writable.
    private static String defaultUrl() {
        if (System.getProperty("jpackage.app-path") == null) {
            return "jdbc:sqlite:restaurant_management.db";
        }
        java.nio.file.Path dir = java.nio.file.Paths.get(
                System.getProperty("user.home"), "RestaurantManagementSystem");
        try {
            java.nio.file.Files.createDirectories(dir);
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot create data folder " + dir, ex);
        }
        return "jdbc:sqlite:" + dir.resolve("restaurant_management.db");
    }

    public static Connection open() throws SQLException {
        String url = System.getenv().getOrDefault("RMS_DB_URL", DEFAULT_URL);
        initialize(url);
        Connection connection = DriverManager.getConnection(url);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
        }
        return connection;
    }

    private static void initialize(String url) throws SQLException {
        if (initialized) {
            return;
        }
        synchronized (Database.class) {
            if (initialized) {
                return;
            }
            try (Connection connection = DriverManager.getConnection(url);
                 Statement statement = connection.createStatement();
                 InputStream schema = Database.class.getResourceAsStream("/schema.sql")) {
                if (schema == null) {
                    throw new SQLException("Database schema resource /schema.sql was not found.");
                }
                statement.execute("PRAGMA foreign_keys = ON");
                String sql = new String(schema.readAllBytes(), StandardCharsets.UTF_8);
                for (String command : sql.split(";")) {
                    if (!command.isBlank()) {
                        statement.execute(command);
                    }
                }
                migrate(connection);
                initialized = true;
            } catch (IOException ex) {
                throw new SQLException("Could not read the database schema.", ex);
            }
        }
    }

    // Adds the POS columns to databases created before this version. Safe to run every time.
    private static void migrate(Connection connection) throws SQLException {
        boolean hasType = false;
        boolean hasTable = false;
        boolean hasSection = false;
        try (Statement statement = connection.createStatement();
             java.sql.ResultSet columns = statement.executeQuery("PRAGMA table_info(restaurant_order)")) {
            while (columns.next()) {
                String name = columns.getString("name");
                hasType |= "order_type".equals(name);
                hasTable |= "table_no".equals(name);
            }
        }
        try (Statement statement = connection.createStatement();
             java.sql.ResultSet columns = statement.executeQuery("PRAGMA table_info(menu_item)")) {
            while (columns.next()) {
                hasSection |= "section".equals(columns.getString("name"));
            }
        }
        try (Statement statement = connection.createStatement()) {
            if (!hasType) {
                statement.execute("ALTER TABLE restaurant_order ADD COLUMN order_type TEXT NOT NULL DEFAULT 'TAKEAWAY'");
            }
            if (!hasTable) {
                statement.execute("ALTER TABLE restaurant_order ADD COLUMN table_no INTEGER");
            }
            if (!hasSection) {
                statement.execute("ALTER TABLE menu_item ADD COLUMN section TEXT NOT NULL DEFAULT 'FOOD'"
                        + " CHECK (section IN ('FOOD', 'HOT_DRINK', 'COLD_DRINK'))");
                // Put the dishes already in the database into Food / Hot drinks / Cold drinks.
                statement.executeUpdate("""
                        UPDATE menu_item SET section = (
                            SELECT CASE
                                WHEN lower(c.name) LIKE '%iced%' OR lower(c.name) LIKE '%cold%'
                                     OR lower(c.name) LIKE '%juice%' OR lower(c.name) LIKE '%soda%'
                                     OR lower(c.name) LIKE '%shake%' OR lower(c.name) LIKE '%smoothie%'
                                     OR lower(c.name) LIKE '%mocktail%' OR lower(c.name) LIKE '%soft drink%'
                                    THEN 'COLD_DRINK'
                                WHEN lower(c.name) LIKE '%hot%' OR lower(c.name) LIKE '%coffee%'
                                     OR lower(c.name) LIKE '%tea%' OR lower(c.name) LIKE '%espresso%'
                                     OR lower(c.name) LIKE '%cappuccino%' OR lower(c.name) LIKE '%latte%'
                                     OR lower(c.name) LIKE '%mocha%' OR lower(c.name) LIKE '%cocoa%'
                                    THEN 'HOT_DRINK'
                                WHEN lower(c.name) LIKE '%drink%' OR lower(c.name) LIKE '%beverage%'
                                    THEN 'COLD_DRINK'
                                ELSE 'FOOD'
                            END
                            FROM category c WHERE c.category_id = menu_item.category_id)
                        """);
            }
        }
    }
}
