package com.github.k1ritoz.vote2sleep.core.managers;

import com.github.k1ritoz.vote2sleep.core.config.ConfigManager;
import com.github.k1ritoz.vote2sleep.core.data.SleepVote;
import com.github.k1ritoz.vote2sleep.core.data.VotePosition;
import com.github.k1ritoz.vote2sleep.core.spi.ModTaskScheduler;
import com.github.k1ritoz.vote2sleep.core.spi.ModWorld;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

public final class DatabaseService {
    private final Path dataDir;
    private final ConfigManager config;
    private final ModTaskScheduler scheduler;
    private final Logger logger;
    private final Object dbLock = new Object();

    private Connection connection;
    private volatile boolean enabled;

    public DatabaseService(Path dataDir, ConfigManager config, ModTaskScheduler scheduler, Logger logger) {
        this.dataDir = dataDir;
        this.config = config;
        this.scheduler = scheduler;
        this.logger = logger;
    }

    public void reload() {
        synchronized (dbLock) {
            close();
            this.enabled = config.isDatabaseEnabled();
            if (!enabled) {
                return;
            }
            String dbType = config.getDatabaseType();
            if (!"SQLITE".equalsIgnoreCase(dbType)) {
                logger.warning("Unsupported database type: " + dbType + ". Only SQLITE is currently supported.");
                this.enabled = false;
                return;
            }
            try {
                Class.forName("org.sqlite.JDBC");
                Files.createDirectories(dataDir);
                String url = "jdbc:sqlite:" + dataDir.resolve("vote2sleep.db").toAbsolutePath();
                this.connection = DriverManager.getConnection(url);
                createTables();
                logger.info("SQLite database connection established.");
            } catch (ClassNotFoundException e) {
                logger.warning("SQLite JDBC driver (org.sqlite.JDBC) is not installed on the server classpath; disabling database stats.");
                this.enabled = false;
            } catch (Exception e) {
                logger.severe("Failed to initialize SQLite database: " + e.getMessage());
                this.enabled = false;
            }
        }
    }

    private void createTables() throws SQLException {
        String skipEventsSql = """
            CREATE TABLE IF NOT EXISTS skip_events (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                world_name TEXT NOT NULL,
                world_uuid TEXT NOT NULL,
                skip_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                voter_count INTEGER NOT NULL,
                skip_type TEXT NOT NULL
            )
        """;
        String votesSql = """
            CREATE TABLE IF NOT EXISTS votes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                skip_event_id INTEGER,
                player_uuid TEXT NOT NULL,
                player_name TEXT NOT NULL,
                vote_time TIMESTAMP NOT NULL,
                location_x REAL,
                location_y REAL,
                location_z REAL,
                FOREIGN KEY (skip_event_id) REFERENCES skip_events (id)
            )
        """;
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(skipEventsSql);
            stmt.execute(votesSql);
        }
    }

    public void saveSkipEvent(ModWorld world, List<SleepVote> votes, boolean wasNight, boolean wasStormy) {
        if (!enabled || world == null || votes == null) {
            return;
        }
        String worldKey = world.getKey();
        String worldUuid = world.getId().toString();
        String skipType = wasNight && wasStormy ? "NIGHT_STORM" : (wasNight ? "NIGHT" : (wasStormy ? "STORM" : "UNKNOWN"));
        List<VoteRecord> snapshot = votes.stream().map(VoteRecord::from).toList();

        Runnable work = () -> insertSkipEvent(worldKey, worldUuid, skipType, snapshot);
        if (scheduler != null) {
            scheduler.runAsync(work);
        } else {
            work.run();
        }
    }

    void insertSkipEvent(String worldKey, String worldUuid, String skipType, List<VoteRecord> votes) {
        synchronized (dbLock) {
            if (!enabled || connection == null) {
                return;
            }
            try {
                int skipEventId;
                try (PreparedStatement stmt = connection.prepareStatement(
                        "INSERT INTO skip_events (world_name, world_uuid, voter_count, skip_type) VALUES (?, ?, ?, ?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    stmt.setString(1, worldKey);
                    stmt.setString(2, worldUuid);
                    stmt.setInt(3, votes.size());
                    stmt.setString(4, skipType);
                    stmt.executeUpdate();
                    try (ResultSet keys = stmt.getGeneratedKeys()) {
                        if (!keys.next()) {
                            return;
                        }
                        skipEventId = keys.getInt(1);
                    }
                }

                try (PreparedStatement stmt = connection.prepareStatement(
                        "INSERT INTO votes (skip_event_id, player_uuid, player_name, vote_time, location_x, location_y, location_z) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                    for (VoteRecord vote : votes) {
                        stmt.setInt(1, skipEventId);
                        stmt.setString(2, vote.playerUuid().toString());
                        stmt.setString(3, vote.playerName());
                        stmt.setTimestamp(4, Timestamp.valueOf(vote.timestamp()));
                        stmt.setDouble(5, vote.x());
                        stmt.setDouble(6, vote.y());
                        stmt.setDouble(7, vote.z());
                        stmt.addBatch();
                    }
                    stmt.executeBatch();
                }
            } catch (SQLException e) {
                logger.warning("Failed to save skip event to SQLite: " + e.getMessage());
            }
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void close() {
        synchronized (dbLock) {
            if (connection != null) {
                try {
                    if (!connection.isClosed()) {
                        connection.close();
                    }
                } catch (SQLException e) {
                    logger.warning("Error closing SQLite database: " + e.getMessage());
                } finally {
                    connection = null;
                }
            }
        }
    }

    record VoteRecord(UUID playerUuid, String playerName, LocalDateTime timestamp, double x, double y, double z) {
        static VoteRecord from(SleepVote vote) {
            VotePosition pos = vote.getPosition();
            return new VoteRecord(
                    vote.getPlayerUuid(),
                    vote.getPlayerName(),
                    vote.getTimestamp(),
                    pos != null ? pos.x() : 0.0,
                    pos != null ? pos.y() : 0.0,
                    pos != null ? pos.z() : 0.0
            );
        }
    }
}
