package com.github.k1ritoz.vote2sleep.core.spi;

import com.github.k1ritoz.vote2sleep.core.text.RichText;

import java.util.UUID;

public interface ModPlayer extends ModCommandSender {
    UUID getUuid();

    boolean isOnline();

    ModWorld getWorld();

    String getGameModeName();

    double getX();

    double getY();

    double getZ();

    float getYaw();

    float getPitch();

    void sendActionBar(RichText text);

    void sendTitle(RichText title, RichText subtitle, int fadeInTicks, int stayTicks, int fadeOutTicks);

    void playSound(String soundId, float volume, float pitch);

    void resetTimeSinceRest();

    void healFull();

    void feedFull();

    default boolean hasTag(String tag) {
        return false;
    }

    @Override
    default boolean isPlayer() {
        return true;
    }

    @Override
    default ModPlayer asPlayer() {
        return this;
    }
}
