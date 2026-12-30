package com.github.k1ritoz.vote2sleep.core.spi;

import com.github.k1ritoz.vote2sleep.core.text.RichText;

import java.util.List;
import java.util.UUID;

public interface ModWorld {
    String getKey();

    UUID getId();

    long getFullTime();

    default long getTimeOfDay() {
        return Math.floorMod(getFullTime(), 24000L);
    }

    void setFullTime(long fullTime);

    boolean isRaining();

    boolean isThundering();

    void clearWeather();

    List<ModPlayer> getPlayers();

    ModBossBar createBossBar(RichText title, BossBarColor color, BossBarStyle style);

    void spawnParticle(String particleId, double x, double y, double z,
                       int count, double dx, double dy, double dz, double speed);

    void strikeVisualLightning(double x, double y, double z);
}
