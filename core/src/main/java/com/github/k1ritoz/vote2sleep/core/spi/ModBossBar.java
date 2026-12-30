package com.github.k1ritoz.vote2sleep.core.spi;

import com.github.k1ritoz.vote2sleep.core.text.RichText;

import java.util.Collection;

public interface ModBossBar {
    void setTitle(RichText title);

    void setProgress(double progress);

    void setColor(BossBarColor color);

    void setStyle(BossBarStyle style);

    void setVisible(boolean visible);

    void addPlayer(ModPlayer player);

    void removePlayer(ModPlayer player);

    void removeAll();

    Collection<ModPlayer> getPlayers();
}
