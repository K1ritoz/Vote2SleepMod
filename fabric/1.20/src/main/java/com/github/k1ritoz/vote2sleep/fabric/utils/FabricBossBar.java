package com.github.k1ritoz.vote2sleep.fabric.utils;

import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.UUID;

/**
 * Enhanced FabricBossBar implementation for MC 1.20
 * Updated with improved error handling and 1.20 specific features
 */
public class FabricBossBar extends ServerBossBar {

    private final UUID id;
    private boolean isRemoved = false;

    public FabricBossBar(String title, String colorStr, String styleStr) {
        super(Text.literal(title),
                parseColor(colorStr),
                parseStyle(styleStr));
        this.id = UUID.randomUUID();
        this.setPercent(0.0f);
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
        if (!isRemoved) {
            this.setName(Text.literal(title));
        }
    }

    public void setProgress(double progress) {
        if (!isRemoved) {
            this.setPercent((float) Math.max(0.0, Math.min(1.0, progress)));
        }
    }

    @Override
    public void addPlayer(ServerPlayerEntity player) {
        if (!isRemoved && player != null) {
            try {
                super.addPlayer(player);
            } catch (Exception e) {
                // Silently handle any issues with adding players
            }
        }
    }

    @Override
    public void removePlayer(ServerPlayerEntity player) {
        if (!isRemoved && player != null) {
            try {
                super.removePlayer(player);
            } catch (Exception e) {
                // Silently handle any issues with removing players
            }
        }
    }

    @Override
    public void setVisible(boolean visible) {
        if (!isRemoved) {
            try {
                super.setVisible(visible);
            } catch (Exception e) {
                // Handle visibility issues gracefully
            }
        }
    }

    /**
     * Enhanced remove method for 1.20
     * Ensures proper cleanup of all references
     */
    public void remove() {
        if (!isRemoved) {
            isRemoved = true;
            try {
                this.setVisible(false);
                this.clearPlayers();
            } catch (Exception e) {
                // Handle cleanup errors gracefully
            }
        }
    }

    /**
     * Check if this boss bar has been removed
     */
    public boolean isRemoved() {
        return isRemoved;
    }

    /**
     * Get the number of players currently viewing this boss bar
     */
    public int getPlayerCount() {
        return this.getPlayers().size();
    }
}