package com.github.k1ritoz.vote2sleep.utils;

import java.io.File;
import java.util.List;
import java.util.UUID;

public interface PlatformHelper {
    // Logging
    org.apache.logging.log4j.Logger getLogger();

    // Config
    File getConfigDirectory();

    // World operations
    String getWorldName(Object world);
    long getWorldTime(Object world);
    boolean isWorldStormy(Object world);
    void skipNight(Object world);
    void clearWeather(Object world);
    List<Object> getPlayersInWorld(Object world);
    void spawnParticles(Object world, String particle, double x, double y, double z,
                        int count, double offsetX, double offsetY, double offsetZ, double speed);
    Object getWorldByName(String worldName);

    // Player operations
    String getPlayerName(Object player);
    UUID getPlayerUUID(Object player);
    double[] getPlayerPosition(Object player);
    float getPlayerYaw(Object player);
    Object getPlayerWorld(Object player);
    String getPlayerGameMode(Object player);
    boolean isPlayerOp(Object player);
    Object getPlayerByUUID(UUID uuid);
    List<Object> getAllOnlinePlayers();
    void sendMessage(Object player, String message);
    void sendActionBar(Object player, String message);
    void sendTitle(Object player, String title, String subtitle, int fadeIn, int stay, int fadeOut);
    void playSound(Object player, String sound, float volume, float pitch);
    void healPlayer(Object player);
    void feedPlayer(Object player);
    void resetPlayerSleepStatistics(Object player);

    // Permission operations
    Boolean hasPermission(Object player, String permission);

    // Boss bar operations
    Object createBossBar(String title, String color, String style);
    void updateBossBar(Object bossBar, String title, double progress);
    void addPlayerToBossBar(Object bossBar, Object player);
    void removePlayerFromBossBar(Object bossBar, Object player);
    void showBossBar(Object bossBar);
    void hideBossBar(Object bossBar);
    void removeBossBar(Object bossBar);

    // Task scheduling
    void runTaskLater(Runnable task, long delayTicks);
}