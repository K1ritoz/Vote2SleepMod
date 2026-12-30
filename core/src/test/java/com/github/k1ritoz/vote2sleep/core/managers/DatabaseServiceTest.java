package com.github.k1ritoz.vote2sleep.core.managers;

import com.github.k1ritoz.vote2sleep.core.config.ConfigManager;
import com.github.k1ritoz.vote2sleep.core.data.SleepVote;
import com.github.k1ritoz.vote2sleep.core.data.VotePosition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseServiceTest {
    @TempDir
    Path tempDir;

    @Test
    void persistsSkipEventsAndVotesToSqlite() throws Exception {
        ConfigManager cfg = new ConfigManager(tempDir, Logger.getLogger("db-test"));
        cfg.load();
        Path cfgPath = tempDir.resolve("config.yml");
        String content = Files.readString(cfgPath).replace("enabled: false\n    type: \"SQLITE\"", "enabled: true\n    type: \"SQLITE\"");
        Files.writeString(cfgPath, content);
        cfg.reload();

        DatabaseService db = new DatabaseService(tempDir, cfg, null, Logger.getLogger("db-test"));
        db.reload();
        assertTrue(db.isEnabled());

        SleepVote vote = new SleepVote(UUID.randomUUID(), "Steve", LocalDateTime.now(), new VotePosition("minecraft:overworld", 10, 64, -5));
        db.insertSkipEvent("minecraft:overworld", UUID.randomUUID().toString(), "NIGHT",
                List.of(DatabaseService.VoteRecord.from(vote)));
        db.close();

        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + tempDir.resolve("vote2sleep.db").toAbsolutePath())) {
            try (ResultSet rs = conn.createStatement().executeQuery("SELECT COUNT(*) FROM skip_events")) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt(1));
            }
            try (ResultSet rs = conn.createStatement().executeQuery("SELECT COUNT(*) FROM votes")) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt(1));
            }
        }
    }
}
