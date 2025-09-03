package com.github.k1ritoz.vote2sleep.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.github.k1ritoz.vote2sleep.Vote2Sleep;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private Config config;
    private File configFile;

    private Map<String, WorldSettings> worldSettings;
    private File worldsFile;

    public void load() {
        File configDir = Vote2Sleep.getInstance().getPlatformHelper().getConfigDirectory();

        // Carregar vote2sleep.json
        configFile = new File(configDir, "vote2sleep.json");
        if (!configFile.exists()) {
            config = createDefaultConfig();
            save();
        } else {
            try (FileReader reader = new FileReader(configFile)) {
                config = GSON.fromJson(reader, Config.class);
                if (config == null) {
                    config = createDefaultConfig();
                    save();
                }
            } catch (Exception e) {
                Vote2Sleep.getInstance().getLogger().error("Failed to load vote2sleep.json, using defaults", e);
                config = createDefaultConfig();
            }
        }

        // Carregar worlds.json
        worldsFile = new File(configDir, "worlds.json");
        if (!worldsFile.exists()) {
            worldSettings = new HashMap<>();
            saveWorlds();
        } else {
            try (FileReader reader = new FileReader(worldsFile)) {
                Type type = new TypeToken<Map<String, WorldSettings>>(){}.getType();
                worldSettings = GSON.fromJson(reader, type);
                if (worldSettings == null) worldSettings = new HashMap<>();
            } catch (Exception e) {
                Vote2Sleep.getInstance().getLogger().error("Failed to load worlds.json, using defaults", e);
                worldSettings = new HashMap<>();
            }
        }
    }

    public void save() {
        try (FileWriter writer = new FileWriter(configFile)) {
            GSON.toJson(config, writer);
        } catch (Exception e) {
            Vote2Sleep.getInstance().getLogger().error("Failed to save vote2sleep.json", e);
        }
    }

    public void saveWorlds() {
        try (FileWriter writer = new FileWriter(worldsFile)) {
            GSON.toJson(worldSettings, writer);
        } catch (Exception e) {
            Vote2Sleep.getInstance().getLogger().error("Failed to save worlds.json", e);
        }
    }

    // ----- World getters/setters -----
    private WorldSettings getOrCreateWorld(String worldName) {
        return worldSettings.computeIfAbsent(worldName, k -> createDefaultWorldSettings());
    }

    public boolean isWorldEnabled(String worldName) {
        WorldSettings ws = getOrCreateWorld(worldName);
        return ws.enabled != null ? ws.enabled : true;
    }

    public double getVotePercentage(String worldName) {
        WorldSettings ws = getOrCreateWorld(worldName);
        return ws.votePercentage != null ? ws.votePercentage : config.votePercentage;
    }

    public int getMinimumPlayers(String worldName) {
        WorldSettings ws = getOrCreateWorld(worldName);
        return ws.minimumPlayers != null ? ws.minimumPlayers : config.minimumPlayers;
    }

    public int getMaximumPlayers(String worldName) {
        WorldSettings ws = getOrCreateWorld(worldName);
        return ws.maximumPlayers != null ? ws.maximumPlayers : config.maximumPlayers;
    }

    public boolean isStormSkipAllowed(String worldName) {
        WorldSettings ws = getOrCreateWorld(worldName);
        return ws.allowStormSkip != null ? ws.allowStormSkip : config.allowStormSkip;
    }

    public boolean isNightSkipAllowed(String worldName) {
        WorldSettings ws = getOrCreateWorld(worldName);
        return ws.allowNightSkip != null ? ws.allowNightSkip : config.allowNightSkip;
    }

    public void setWorldEnabled(String worldName, boolean enabled) {
        WorldSettings ws = getOrCreateWorld(worldName);
        ws.enabled = enabled;
        saveWorlds();
    }

    public void setVotePercentage(String worldName, double value) {
        WorldSettings ws = getOrCreateWorld(worldName);
        ws.votePercentage = value;
        saveWorlds();
    }

    public void setMinimumPlayers(String worldName, int value) {
        WorldSettings ws = getOrCreateWorld(worldName);
        ws.minimumPlayers = value;
        saveWorlds();
    }

    public void setMaximumPlayers(String worldName, int value) {
        WorldSettings ws = getOrCreateWorld(worldName);
        ws.maximumPlayers = value;
        saveWorlds();
    }

    public void setStormSkipAllowed(String worldName, boolean allowed) {
        WorldSettings ws = getOrCreateWorld(worldName);
        ws.allowStormSkip = allowed;
        saveWorlds();
    }

    public void setNightSkipAllowed(String worldName, boolean allowed) {
        WorldSettings ws = getOrCreateWorld(worldName);
        ws.allowNightSkip = allowed;
        saveWorlds();
    }

    private WorldSettings createDefaultWorldSettings() {
        WorldSettings ws = new WorldSettings();
        ws.enabled = true;
        ws.votePercentage = config.votePercentage;
        ws.minimumPlayers = config.minimumPlayers;
        ws.maximumPlayers = config.maximumPlayers;
        ws.allowStormSkip = config.allowStormSkip;
        ws.allowNightSkip = config.allowNightSkip;
        return ws;
    }

    // ----- Global getters -----
    public String getLanguage() { return config.language; }
    public double getVotePercentage() { return config.votePercentage; }
    public int getMinimumPlayers() { return config.minimumPlayers; }
    public int getMaximumPlayers() { return config.maximumPlayers; }
    public int getSkipDelaySeconds() { return config.skipDelaySeconds; }
    public int getVoteTimeoutSeconds() { return config.voteTimeoutSeconds; }
    public boolean isStormSkipAllowed() { return config.allowStormSkip; }
    public boolean isNightSkipAllowed() { return config.allowNightSkip; }
    public boolean shouldResetStatistics() { return config.resetStatistics; }
    public boolean shouldHealPlayers() { return config.healPlayers; }
    public boolean shouldFeedPlayers() { return config.feedPlayers; }
    public boolean shouldClearWeather() { return config.clearWeather; }
    public DisplaySettings getDisplaySettings() { return config.displaySettings; }
    public AdvancedSettings getAdvancedSettings() { return config.advancedSettings; }

    // ----- Config classes -----
    public static class Config {
        public String language;
        public double votePercentage;
        public int minimumPlayers;
        public int maximumPlayers;
        public int skipDelaySeconds;
        public int voteTimeoutSeconds;
        public boolean allowStormSkip;
        public boolean allowNightSkip;
        public boolean resetStatistics;
        public boolean healPlayers;
        public boolean feedPlayers;
        public boolean clearWeather;
        public DisplaySettings displaySettings;
        public AdvancedSettings advancedSettings;
    }

    public static class WorldSettings {
        public Boolean enabled;
        public Double votePercentage;
        public Integer minimumPlayers;
        public Integer maximumPlayers;
        public Boolean allowStormSkip;
        public Boolean allowNightSkip;
    }

    public static class DisplaySettings {
        public BossBarSettings bossBar;
        public ActionBarSettings actionBar;
        public ChatSettings chat;
        public SoundSettings sounds;
        public TitleSettings title;
    }

    public static class BossBarSettings {
        public boolean enabled;
        public String color;
        public String style;
    }

    public static class ActionBarSettings { public boolean enabled; }
    public static class ChatSettings { public boolean enabled; }
    public static class SoundSettings {
        public boolean enabled;
        public String voteSound;
        public String skipSound;
    }
    public static class TitleSettings { public boolean enabled; }
    public static class AdvancedSettings {
        public boolean debugMode;
        public List<String> exemptGameModes;
        public List<String> exemptPermissions;
        public boolean bedInteraction;
    }

    private Config createDefaultConfig() {
        Config defaultConfig = new Config();
        defaultConfig.language = "en_us";
        defaultConfig.votePercentage = 0.5;
        defaultConfig.minimumPlayers = 1;
        defaultConfig.maximumPlayers = -1;
        defaultConfig.skipDelaySeconds = 3;
        defaultConfig.voteTimeoutSeconds = 60;
        defaultConfig.allowStormSkip = true;
        defaultConfig.allowNightSkip = true;
        defaultConfig.resetStatistics = true;
        defaultConfig.healPlayers = false;
        defaultConfig.feedPlayers = false;
        defaultConfig.clearWeather = true;

        defaultConfig.displaySettings = new DisplaySettings();
        defaultConfig.displaySettings.bossBar = new BossBarSettings();
        defaultConfig.displaySettings.bossBar.enabled = true;
        defaultConfig.displaySettings.bossBar.color = "BLUE";
        defaultConfig.displaySettings.bossBar.style = "PROGRESS";

        defaultConfig.displaySettings.actionBar = new ActionBarSettings();
        defaultConfig.displaySettings.actionBar.enabled = true;

        defaultConfig.displaySettings.chat = new ChatSettings();
        defaultConfig.displaySettings.chat.enabled = true;

        defaultConfig.displaySettings.sounds = new SoundSettings();
        defaultConfig.displaySettings.sounds.enabled = true;
        defaultConfig.displaySettings.sounds.voteSound = "minecraft:block.note_block.chime";
        defaultConfig.displaySettings.sounds.skipSound = "minecraft:entity.experience_orb.pickup";

        defaultConfig.displaySettings.title = new TitleSettings();
        defaultConfig.displaySettings.title.enabled = true;

        defaultConfig.advancedSettings = new AdvancedSettings();
        defaultConfig.advancedSettings.debugMode = false;
        defaultConfig.advancedSettings.exemptGameModes = Arrays.asList("SPECTATOR", "CREATIVE");
        defaultConfig.advancedSettings.exemptPermissions = Arrays.asList("vote2sleep.exempt");
        defaultConfig.advancedSettings.bedInteraction = true;

        return defaultConfig;
    }
}
