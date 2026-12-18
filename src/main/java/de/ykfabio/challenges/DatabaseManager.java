package de.ykfabio.challenges;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class DatabaseManager implements AutoCloseable {
    private final HikariDataSource dataSource;
    private final ExecutorService executor = Executors.newFixedThreadPool(4, runnable -> {
        Thread thread = new Thread(runnable, "ykfabio-database");
        thread.setDaemon(true);
        return thread;
    });
    private final String prefix;

    public DatabaseManager(String host, int port, String database, String username, String password,
                           String parameters, int poolSize, String prefix) {
        if (!prefix.matches("[A-Za-z0-9_]{1,32}")) {
            throw new IllegalArgumentException("Invalid database table prefix");
        }
        if (!host.matches("[A-Za-z0-9._:-]{1,253}") || port < 1 || port > 65535
                || !database.matches("[A-Za-z0-9_]{1,64}")) {
            throw new IllegalArgumentException("Invalid database host, port, or database name");
        }
        this.prefix = prefix;

        HikariConfig config = new HikariConfig();
        String query = parameters == null || parameters.isBlank() ? "" : "?" + parameters;
        config.setJdbcUrl("jdbc:mariadb://" + host + ":" + port + "/" + database + query);
        config.setUsername(username);
        config.setPassword(password);
        config.setMaximumPoolSize(Math.max(2, Math.min(poolSize, 20)));
        config.setMinimumIdle(1);
        config.setConnectionTimeout(8_000);
        config.setValidationTimeout(4_000);
        config.setInitializationFailTimeout(-1);
        config.setPoolName("ykfabio-challenges-" + host);
        this.dataSource = new HikariDataSource(config);
    }

    public String table(String name) {
        if (!name.matches("[a-z_]+")) {
            throw new IllegalArgumentException("Invalid table name");
        }
        return "`" + prefix + name + "`";
    }

    public <T> CompletableFuture<T> query(SqlFunction<Connection, T> action) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection connection = dataSource.getConnection()) {
                return action.apply(connection);
            } catch (Exception exception) {
                throw new java.util.concurrent.CompletionException(exception);
            }
        }, executor);
    }

    public CompletableFuture<Void> initializeSchema() {
        return query(connection -> {
            try (var statement = connection.createStatement()) {
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + table("teams") + " (" +
                        "team_id CHAR(36) NOT NULL PRIMARY KEY, team_name VARCHAR(32) NOT NULL UNIQUE, " +
                        "server_id VARCHAR(64) NULL, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP) ENGINE=InnoDB");
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + table("team_members") + " (" +
                        "player_uuid CHAR(36) NOT NULL PRIMARY KEY, player_name VARCHAR(16) NOT NULL, " +
                        "team_id CHAR(36) NULL, joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                        "INDEX idx_team_id (team_id)) ENGINE=InnoDB");
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + table("backpacks") + " (" +
                        "team_id CHAR(36) NOT NULL PRIMARY KEY, inventory_data MEDIUMTEXT NULL, " +
                        "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP) ENGINE=InnoDB");
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + table("spec_snapshots") + " (" +
                        "player_uuid CHAR(36) NOT NULL PRIMARY KEY, snapshot_data MEDIUMTEXT NOT NULL, " +
                        "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP) ENGINE=InnoDB");
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + table("network_players") + " (" +
                        "player_uuid CHAR(36) NOT NULL PRIMARY KEY, player_name VARCHAR(16) NOT NULL, " +
                        "server_id VARCHAR(64) NULL, online TINYINT(1) NOT NULL DEFAULT 0, " +
                        "is_admin TINYINT(1) NOT NULL DEFAULT 0, excluded TINYINT(1) NOT NULL DEFAULT 0, " +
                        "last_seen TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), INDEX idx_player_name (player_name), " +
                        "INDEX idx_presence (online,last_seen)) ENGINE=InnoDB");
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + table("network_state") + " (" +
                        "id TINYINT NOT NULL PRIMARY KEY, selected_challenge_name VARCHAR(128) NULL, " +
                        "selected_challenge_description TEXT NULL, timer_seconds BIGINT NOT NULL DEFAULT 0, " +
                        "timer_is_set TINYINT(1) NOT NULL DEFAULT 0, timer_started_at BIGINT NULL, " +
                        "timer_running TINYINT(1) NOT NULL DEFAULT 0, active_run_id CHAR(36) NULL, " +
                        "reset_id CHAR(36) NULL, reset_pending TINYINT(1) NOT NULL DEFAULT 0) ENGINE=InnoDB");
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + table("settings") + " (" +
                        "setting_key VARCHAR(64) NOT NULL PRIMARY KEY, setting_value VARCHAR(255) NOT NULL) ENGINE=InnoDB");
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + table("reset_acks") + " (" +
                        "reset_id CHAR(36) NOT NULL, server_id VARCHAR(64) NOT NULL, " +
                        "acknowledged_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY(reset_id,server_id)) ENGINE=InnoDB");
                statement.executeUpdate("INSERT IGNORE INTO " + table("network_state") + " (id) VALUES (1)");
                statement.executeUpdate("INSERT IGNORE INTO " + table("settings") +
                        " (setting_key,setting_value) VALUES ('pvp','true'),('keep_inventory','false'),('mob_spawning','true')");
            }
            return null;
        });
    }

    public CompletableFuture<Boolean> isAdmin(UUID playerId) {
        return query(connection -> {
            String sql = "SELECT is_admin FROM " + table("network_players") + " WHERE player_uuid = ?";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, playerId.toString());
                try (ResultSet result = statement.executeQuery()) {
                    return result.next() && result.getBoolean("is_admin");
                }
            }
        });
    }

    public CompletableFuture<Void> grantAdminRank(UUID playerId, String playerName) {
        return query(connection -> {
            String sql = "INSERT INTO " + table("network_players") +
                    " (player_uuid, player_name, is_admin, online, last_seen) " +
                    "VALUES (?, ?, 1, 0, CURRENT_TIMESTAMP(3)) " +
                    "ON DUPLICATE KEY UPDATE player_name = VALUES(player_name), " +
                    "is_admin = 1, last_seen = CURRENT_TIMESTAMP(3)";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, playerId.toString());
                statement.setString(2, playerName);
                statement.executeUpdate();
            }
            return null;
        });
    }

    public String prefix() {
        return prefix;
    }

    @Override
    public void close() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            executor.shutdownNow();
        }
        dataSource.close();
    }

    @FunctionalInterface
    public interface SqlFunction<T, R> {
        R apply(T value) throws Exception;
    }
}
