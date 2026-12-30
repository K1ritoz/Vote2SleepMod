package com.github.k1ritoz.vote2sleep.core.spi;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

public interface ServerPlatform {
    String getPlatformName();

    String getModVersion();

    String getMinecraftVersion();

    Path getConfigDir();

    List<ModWorld> getWorlds();

    ModWorld findWorld(String key);

    List<ModPlayer> getOnlinePlayers();

    ModPlayer findPlayer(String name);

    ModPlayer findPlayer(UUID uuid);

    double getTps();

    ModTaskScheduler getScheduler();

    ModHooks getHooks();

    Logger getLogger();
}
