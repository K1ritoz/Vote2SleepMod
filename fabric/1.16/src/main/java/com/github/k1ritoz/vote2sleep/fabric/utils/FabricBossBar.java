package com.github.k1ritoz.vote2sleep.fabric.utils;

import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.LiteralText;

import java.util.UUID;

public class FabricBossBar extends ServerBossBar {

    private final UUID id;

    public FabricBossBar(String title, String colorStr, String styleStr) {
        super(new LiteralText(title),
                parseColor(colorStr),
                parseStyle(styleStr));
        this.id = UUID.randomUUID();
        this.setPercent(0.0f); // progresso inicial
        this.setVisible(false);
    }

    private static BossBar.Color parseColor(String colorStr) {
        try {
            return BossBar.Color.valueOf(colorStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            return BossBar.Color.BLUE;
        }
    }

    private static BossBar.Style parseStyle(String styleStr) {
        try {
            return BossBar.Style.valueOf(styleStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            return BossBar.Style.PROGRESS;
        }
    }

    public UUID getId() {
        return id;
    }

    public void setTitle(String title) {
        this.setName(new LiteralText(title));
    }

    public void setProgress(double progress) {
        this.setPercent((float) Math.max(0.0, Math.min(1.0, progress)));
    }

    public void addPlayer(ServerPlayerEntity player) {
        super.addPlayer(player);
    }

    public void removePlayer(ServerPlayerEntity player) {
        super.removePlayer(player);
    }

    public void remove() {
        this.clearPlayers();
    }
}
