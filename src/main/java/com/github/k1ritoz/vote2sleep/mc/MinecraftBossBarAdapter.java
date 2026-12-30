package com.github.k1ritoz.vote2sleep.mc;

import com.github.k1ritoz.vote2sleep.core.spi.BossBarColor;
import com.github.k1ritoz.vote2sleep.core.spi.BossBarStyle;
import com.github.k1ritoz.vote2sleep.core.spi.ModBossBar;
import com.github.k1ritoz.vote2sleep.core.spi.ModPlayer;
import com.github.k1ritoz.vote2sleep.core.text.RichText;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class MinecraftBossBarAdapter implements ModBossBar {
    private final ServerBossEvent bossEvent;
    private final Map<UUID, ModPlayer> trackedPlayers = new ConcurrentHashMap<>();

    public MinecraftBossBarAdapter(RichText title, BossBarColor color, BossBarStyle style) {
        //? if >=26.1 {
        /*this.bossEvent = new ServerBossEvent(
                UUID.randomUUID(),
                TextComponentConverter.toComponent(title),
                toMcColor(color),
                toMcOverlay(style)
        );*/
        //?} else {
        this.bossEvent = new ServerBossEvent(
                TextComponentConverter.toComponent(title),
                toMcColor(color),
                toMcOverlay(style)
        );
        //?}
        this.bossEvent.setVisible(false);
    }

    @Override
    public void setTitle(RichText title) {
        bossEvent.setName(TextComponentConverter.toComponent(title));
    }

    @Override
    public void setProgress(double progress) {
        bossEvent.setProgress((float) Math.max(0.0, Math.min(1.0, progress)));
    }

    @Override
    public void setColor(BossBarColor color) {
        bossEvent.setColor(toMcColor(color));
    }

    @Override
    public void setStyle(BossBarStyle style) {
        bossEvent.setOverlay(toMcOverlay(style));
    }

    @Override
    public void setVisible(boolean visible) {
        bossEvent.setVisible(visible);
    }

    @Override
    public void addPlayer(ModPlayer player) {
        if (player instanceof MinecraftPlayerAdapter adapter) {
            ServerPlayer sp = adapter.handle();
            bossEvent.addPlayer(sp);
            trackedPlayers.put(player.getUuid(), player);
        }
    }

    @Override
    public void removePlayer(ModPlayer player) {
        if (player instanceof MinecraftPlayerAdapter adapter) {
            bossEvent.removePlayer(adapter.handle());
        }
        trackedPlayers.remove(player.getUuid());
    }

    @Override
    public void removeAll() {
        bossEvent.removeAllPlayers();
        trackedPlayers.clear();
    }

    @Override
    public Collection<ModPlayer> getPlayers() {
        List<ModPlayer> list = new ArrayList<>();
        for (ModPlayer p : trackedPlayers.values()) {
            if (p.isOnline()) {
                list.add(p);
            }
        }
        return list;
    }

    private static BossEvent.BossBarColor toMcColor(BossBarColor color) {
        if (color == null) return BossEvent.BossBarColor.BLUE;
        return switch (color) {
            case PINK -> BossEvent.BossBarColor.PINK;
            case BLUE -> BossEvent.BossBarColor.BLUE;
            case RED -> BossEvent.BossBarColor.RED;
            case GREEN -> BossEvent.BossBarColor.GREEN;
            case YELLOW -> BossEvent.BossBarColor.YELLOW;
            case PURPLE -> BossEvent.BossBarColor.PURPLE;
            case WHITE -> BossEvent.BossBarColor.WHITE;
        };
    }

    private static BossEvent.BossBarOverlay toMcOverlay(BossBarStyle style) {
        if (style == null) return BossEvent.BossBarOverlay.PROGRESS;
        return switch (style) {
            case SOLID -> BossEvent.BossBarOverlay.PROGRESS;
            case SEGMENTED_6 -> BossEvent.BossBarOverlay.NOTCHED_6;
            case SEGMENTED_10 -> BossEvent.BossBarOverlay.NOTCHED_10;
            case SEGMENTED_12 -> BossEvent.BossBarOverlay.NOTCHED_12;
            case SEGMENTED_20 -> BossEvent.BossBarOverlay.NOTCHED_20;
        };
    }
}
