package com.github.k1ritoz.vote2sleep.mc;

import com.github.k1ritoz.vote2sleep.core.Vote2SleepCore;
import com.github.k1ritoz.vote2sleep.core.spi.ModHooks;
import com.github.k1ritoz.vote2sleep.core.spi.ModPlayer;
import com.github.k1ritoz.vote2sleep.core.spi.ModTaskScheduler;
import com.github.k1ritoz.vote2sleep.core.spi.ModWorld;
import com.github.k1ritoz.vote2sleep.core.spi.ServerPlatform;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

public final class MinecraftServerPlatform implements ServerPlatform {
    private final MinecraftServer server;
    private final String platformName;
    private final String modVersion;
    private final String minecraftVersion;
    private final Path configDir;
    private final Logger logger;
    private final MinecraftTickScheduler scheduler;
    private final ModHooksBridge hooks;
    private Vote2SleepCore core;

    public MinecraftServerPlatform(MinecraftServer server, String platformName, String modVersion,
                                   String minecraftVersion, Path configDir, Logger logger) {
        this.server = server;
        this.platformName = platformName;
        this.modVersion = modVersion;
        this.minecraftVersion = minecraftVersion;
        this.configDir = configDir;
        this.logger = logger;
        this.scheduler = new MinecraftTickScheduler(logger);
        this.hooks = new ModHooksBridge(() -> core != null ? core.getConfigManager() : null);
    }

    public void attachCore(Vote2SleepCore core) {
        this.core = core;
    }

    public MinecraftServer getServer() {
        return server;
    }

    public MinecraftTickScheduler getTickScheduler() {
        return scheduler;
    }

    @Override
    public String getPlatformName() {
        return platformName;
    }

    @Override
    public String getModVersion() {
        return modVersion;
    }

    @Override
    public String getMinecraftVersion() {
        return minecraftVersion;
    }

    @Override
    public Path getConfigDir() {
        return configDir;
    }

    @Override
    public List<ModWorld> getWorlds() {
        List<ModWorld> result = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            result.add(new MinecraftWorldAdapter(level));
        }
        return result;
    }

    @Override
    public ModWorld findWorld(String key) {
        if (key == null || key.isBlank()) return null;
        for (ServerLevel level : server.getAllLevels()) {
            MinecraftWorldAdapter adapter = new MinecraftWorldAdapter(level);
            if (adapter.getKey().equalsIgnoreCase(key)) {
                return adapter;
            }
        }
        return null;
    }

    @Override
    public List<ModPlayer> getOnlinePlayers() {
        List<ModPlayer> result = new ArrayList<>();
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            result.add(new MinecraftPlayerAdapter(sp));
        }
        return result;
    }

    @Override
    public ModPlayer findPlayer(String name) {
        if (name == null || name.isBlank()) return null;
        ServerPlayer sp = server.getPlayerList().getPlayerByName(name);
        return sp != null ? new MinecraftPlayerAdapter(sp) : null;
    }

    @Override
    public ModPlayer findPlayer(UUID uuid) {
        if (uuid == null) return null;
        ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
        return sp != null ? new MinecraftPlayerAdapter(sp) : null;
    }

    @Override
    public double getTps() {
        //? if >=1.20.4 {
        double avgMs = server.getAverageTickTimeNanos() / 1_000_000.0;
        //?} else {
        /*double avgMs = server.getAverageTickTime();*/
        //?}
        if (avgMs <= 0.0) return 20.0;
        return Math.min(20.0, 1000.0 / avgMs);
    }

    @Override
    public ModTaskScheduler getScheduler() {
        return scheduler;
    }

    @Override
    public ModHooks getHooks() {
        return hooks;
    }

    @Override
    public Logger getLogger() {
        return logger;
    }
}
