package com.github.k1ritoz.vote2sleep.core.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public final class ConfigManager {
    private final Path dataDir;
    private final Logger logger;
    private final AutoConfigUpdater autoUpdater;

    private YamlDocument config = new YamlDocument();
    private YamlDocument worldConfig = new YamlDocument();
    private Path configFile;
    private Path worldsFile;

    public ConfigManager(Path dataDir, Logger logger) {
        this.dataDir = dataDir;
        this.logger = logger;
        this.autoUpdater = new AutoConfigUpdater(dataDir, logger);
    }

    public void load() {
        try {
            Files.createDirectories(dataDir);
        } catch (IOException e) {
            logger.severe("Could not create config directory " + dataDir + ": " + e.getMessage());
        }

        this.configFile = dataDir.resolve("config.yml");
        if (!Files.exists(configFile)) {
            copyBundledResource("config.yml", configFile);
        }

        autoUpdater.updateConfigIfNeeded();

        try {
            this.config = Files.exists(configFile) ? YamlDocument.load(configFile) : new YamlDocument();
        } catch (IOException e) {
            logger.severe("Could not read config.yml: " + e.getMessage());
            this.config = new YamlDocument();
        }

        loadWorldsConfig();
    }

    private void loadWorldsConfig() {
        this.worldsFile = dataDir.resolve("worlds.yml");
        if (!Files.exists(worldsFile)) {
            this.worldConfig = new YamlDocument();
            this.worldConfig.setBySegments(true, "worlds", "minecraft:overworld", "enabled");
            saveWorldsConfig();
            return;
        }
        try {
            this.worldConfig = YamlDocument.load(worldsFile);
        } catch (IOException e) {
            logger.severe("Could not read worlds.yml: " + e.getMessage());
            this.worldConfig = new YamlDocument();
        }
    }

    private void copyBundledResource(String name, Path destination) {
        try (InputStream stream = AutoConfigUpdater.getResourceStream(name)) {
            if (stream != null) {
                Files.copy(stream, destination);
            }
        } catch (IOException e) {
            logger.severe("Could not copy default resource " + name + ": " + e.getMessage());
        }
    }

    public void reload() {
        load();
    }

    public AutoConfigUpdater getAutoUpdater() {
        return autoUpdater;
    }

    // World management (literal world keys like "minecraft:overworld" preserved safely)
    public boolean isWorldEnabled(String worldKey) {
        return worldConfig.getBooleanBySegments(false, "worlds", worldKey, "enabled");
    }

    public void enableWorld(String worldKey) {
        worldConfig.setBySegments(true, "worlds", worldKey, "enabled");
        saveWorldsConfig();
    }

    public void disableWorld(String worldKey) {
        worldConfig.setBySegments(false, "worlds", worldKey, "enabled");
        saveWorldsConfig();
    }

    public Set<String> getEnabledWorlds() {
        return worldConfig.getChildKeys("worlds").stream()
                .filter(k -> worldConfig.getBooleanBySegments(false, "worlds", k, "enabled"))
                .collect(Collectors.toSet());
    }

    public double getVotePercentage(String worldKey) {
        return worldConfig.getDoubleBySegments(
                config.getDouble("settings.vote-percentage", 0.5),
                "worlds", worldKey, "vote-percentage");
    }

    public void setVotePercentage(String worldKey, double percentage) {
        worldConfig.setBySegments(percentage, "worlds", worldKey, "vote-percentage");
        saveWorldsConfig();
    }

    private void saveWorldsConfig() {
        try {
            worldConfig.save(worldsFile);
        } catch (IOException e) {
            logger.severe("Could not save worlds.yml: " + e.getMessage());
        }
    }

    // General settings
    public String getLanguage() { return config.getString("settings.language", "en"); }
    public int getMinimumPlayers() { return config.getInt("settings.minimum-players", 1); }
    public int getMaximumPlayers() { return config.getInt("settings.maximum-players", -1); }
    public int getSkipDelaySeconds() { return Math.max(0, config.getInt("settings.skip-delay-seconds", 3)); }
    public int getVoteTimeoutSeconds() { return Math.max(1, config.getInt("settings.vote-timeout-seconds", 60)); }
    public int getVoteCooldownSeconds() { return Math.max(0, config.getInt("settings.vote-cooldown-seconds", 10)); }
    public boolean isStormSkipAllowed() { return config.getBoolean("settings.allow-storm-skip", true); }
    public boolean isNightSkipAllowed() { return config.getBoolean("settings.allow-night-skip", true); }
    public boolean shouldResetStatistics() { return config.getBoolean("settings.reset-statistics", true); }
    public boolean shouldHealPlayers() { return config.getBoolean("settings.heal-players", false); }
    public boolean shouldFeedPlayers() { return config.getBoolean("settings.feed-players", false); }
    public boolean shouldClearWeather() { return config.getBoolean("settings.clear-weather", true); }
    public boolean isBedInteractionEnabled() { return config.getBoolean("settings.bed-interaction", true); }

    // Display settings
    public boolean isBossBarEnabled() { return config.getBoolean("display.boss-bar.enabled", true); }
    public String getBossBarColor() { return config.getString("display.boss-bar.color", "BLUE"); }
    public String getBossBarStyle() { return config.getString("display.boss-bar.style", "SOLID"); }
    public boolean areTitlesEnabled() { return config.getBoolean("display.titles.enabled", true); }
    public int getTitleFadeIn() { return config.getInt("display.titles.fade-in", 10); }
    public int getTitleStay() { return config.getInt("display.titles.stay", 70); }
    public int getTitleFadeOut() { return config.getInt("display.titles.fade-out", 20); }
    public boolean areSoundsEnabled() { return config.getBoolean("display.sounds.enabled", true); }
    public String getVoteSound() { return config.getString("display.sounds.vote-sound", "minecraft:block.note_block.chime"); }
    public String getSkipSound() { return config.getString("display.sounds.skip-sound", "minecraft:entity.experience_orb.pickup"); }
    public boolean isActionBarEnabled() { return config.getBoolean("display.actionbar.enabled", true); }
    public boolean isClickableVoteMessageEnabled() { return config.getBoolean("display.clickable-vote-message", true); }

    // Effects settings
    public boolean isLightningOnSkipEnabled() { return config.getBoolean("effects.lightning-on-skip", false); }
    public double getLightningChance() { return config.getDouble("effects.lightning-chance", 0.3); }
    public boolean areParticleEffectsEnabled() { return config.getBoolean("effects.particle-effects", true); }

    // Dawn animation settings
    public boolean isDawnAnimationEnabled() { return config.getBoolean("animation.dawn.enabled", false); }
    public int getDawnAnimationDuration() { return config.getInt("animation.dawn.duration-seconds", 3); }
    public long getDawnTargetTime() {
        long target = config.getLong("animation.dawn.target-time", 1000L);
        return Math.max(0L, Math.min(target, 12000L));
    }
    public String getDawnEasing() { return config.getString("animation.dawn.easing", "EASE_IN_OUT"); }
    public boolean isDawnTitleEnabled() { return config.getBoolean("animation.dawn.title.enabled", true); }
    public boolean isDawnBossBarEnabled() { return config.getBoolean("animation.dawn.boss-bar.enabled", true); }
    public String getDawnBossBarColor() { return config.getString("animation.dawn.boss-bar.color", "YELLOW"); }
    public String getDawnBossBarStyle() { return config.getString("animation.dawn.boss-bar.style", "SOLID"); }
    public boolean isDawnParticlesEnabled() { return config.getBoolean("animation.dawn.particles.enabled", true); }
    public String getDawnParticleType() { return config.getString("animation.dawn.particles.type", "ENCHANT"); }
    public String getDawnSound() { return config.getString("animation.dawn.sounds.animation-sound", "minecraft:block.amethyst_block.chime"); }
    public String getDawnFinalSound() { return config.getString("animation.dawn.sounds.final-sound", "minecraft:entity.experience_orb.pickup"); }

    // AFK detection settings
    public boolean isAfkDetectionEnabled() { return config.getBoolean("afk-detection.enabled", true); }
    public boolean shouldPreventAfkVoting() { return config.getBoolean("afk-detection.prevent-afk-voting", true); }
    public boolean areAfkHooksEnabled() { return config.getBoolean("afk-detection.hooks.enabled", true); }
    public boolean isScoreboardTagHooksEnabled() { return config.getBoolean("afk-detection.hooks.scoreboard-tags", true); }
    public boolean isVanishApiHookEnabled() { return config.getBoolean("afk-detection.hooks.vanish-api", true); }
    public boolean isInternalAfkDetectionEnabled() { return config.getBoolean("afk-detection.internal.enabled", true); }
    public int getInternalAfkTimeoutSeconds() { return config.getInt("afk-detection.internal.timeout-seconds", 300); }
    public boolean shouldTrackAfkLookMovement() { return config.getBoolean("afk-detection.internal.track-look-movement", false); }

    // Advanced settings
    public boolean isDatabaseEnabled() { return config.getBoolean("advanced.database.enabled", false); }
    public String getDatabaseType() { return config.getString("advanced.database.type", "SQLITE"); }
    public boolean isDebugMode() { return config.getBoolean("advanced.debug-mode", false); }
    public boolean shouldIgnoreNpcs() { return config.getBoolean("advanced.ignore-npcs", true); }
    public boolean shouldIgnoreVanished() { return config.getBoolean("advanced.ignore-vanished", true); }
    public List<String> getExemptGameModes() {
        List<String> list = config.getStringList("advanced.exempt-gamemodes");
        return list.isEmpty() ? List.of("SPECTATOR", "CREATIVE") : list;
    }
    public List<String> getExemptPermissions() {
        List<String> list = config.getStringList("advanced.exempt-permissions");
        return list.isEmpty() ? List.of("vote2sleep.exempt") : list;
    }
}
