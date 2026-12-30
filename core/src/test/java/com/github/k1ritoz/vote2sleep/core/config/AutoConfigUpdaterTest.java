package com.github.k1ritoz.vote2sleep.core.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class AutoConfigUpdaterTest {
    @TempDir
    Path tempDir;

    @Test
    void updatesOldConfigPreservingValuesAndCreatingBackup() throws Exception {
        Path configFile = tempDir.resolve("config.yml");
        Files.writeString(configFile, """
                config-version: "2"
                settings:
                  language: "pt_br"
                  vote-percentage: 0.75
                  obsolete-old-key: true
                """);

        AutoConfigUpdater updater = new AutoConfigUpdater(tempDir, Logger.getLogger("test"));
        assertTrue(updater.updateConfigIfNeeded());

        YamlDocument updated = YamlDocument.load(configFile);
        assertEquals("4", updated.getString("config-version", ""));
        assertEquals("pt_br", updated.getString("settings.language", ""));
        assertEquals(0.75, updated.getDouble("settings.vote-percentage", 0.0), 1e-6);
        assertFalse(updated.contains("settings.obsolete-old-key"));
        assertTrue(updated.contains("animation.dawn.easing"));
        assertTrue(Files.exists(tempDir.resolve("backups")));

        // Running a second time with no changes should not trigger another update
        assertFalse(updater.updateConfigIfNeeded());
    }
}
