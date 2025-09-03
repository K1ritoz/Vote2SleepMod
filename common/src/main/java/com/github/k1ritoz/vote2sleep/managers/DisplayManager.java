package com.github.k1ritoz.vote2sleep.managers;

import com.github.k1ritoz.vote2sleep.Vote2Sleep;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class DisplayManager {
    private final Map<String, Object> worldBossBars = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    public void initialize() {
        Vote2Sleep.getInstance().getLogger().info("Display Manager initialized");
    }

    public void shutdown() {
        // Remove all boss bars
        for (Object bossBar : worldBossBars.values()) {
            Vote2Sleep.getInstance().getPlatformHelper().removeBossBar(bossBar);
        }
        worldBossBars.clear();

        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
        }
    }

    public void updateVoteDisplay(Object world, int currentVotes, int requiredVotes) {
        updateBossBar(world, currentVotes, requiredVotes);
        updateActionBar(world, currentVotes, requiredVotes);

        // Auto-hide boss bar after 5 seconds if no votes
        if (currentVotes == 0) {
            String worldName = Vote2Sleep.getInstance().getPlatformHelper().getWorldName(world);
            scheduler.schedule(() -> {
                hideBossBarIfEmpty(worldName);
            }, 5, TimeUnit.SECONDS);
        }
    }

    private void updateBossBar(Object world, int currentVotes, int requiredVotes) {
        if (!Vote2Sleep.getInstance().getConfigManager().getDisplaySettings().bossBar.enabled) {
            return;
        }

        String worldName = Vote2Sleep.getInstance().getPlatformHelper().getWorldName(world);
        Object bossBar = worldBossBars.get(worldName);

        if (currentVotes == 0) {
            // Hide boss bar when no votes but don't remove it immediately
            if (bossBar != null) {
                Vote2Sleep.getInstance().getPlatformHelper().hideBossBar(bossBar);
            }
            return;
        }

        if (bossBar == null) {
            // Create new boss bar
            String title = Vote2Sleep.getInstance().getTranslationManager().translate("vote2sleep.boss_bar_title", currentVotes, requiredVotes);
            String color = Vote2Sleep.getInstance().getConfigManager().getDisplaySettings().bossBar.color;
            String style = Vote2Sleep.getInstance().getConfigManager().getDisplaySettings().bossBar.style;

            bossBar = Vote2Sleep.getInstance().getPlatformHelper().createBossBar(title, color, style);
            worldBossBars.put(worldName, bossBar);
        }

        // Update boss bar
        String title = Vote2Sleep.getInstance().getTranslationManager().translate("vote2sleep.boss_bar_title", currentVotes, requiredVotes);
        double progress = Math.min((double) currentVotes / requiredVotes, 1.0);

        Vote2Sleep.getInstance().getPlatformHelper().updateBossBar(bossBar, title, progress);
        Vote2Sleep.getInstance().getPlatformHelper().showBossBar(bossBar);

        // Add all world players to boss bar
        List<Object> players = Vote2Sleep.getInstance().getPlatformHelper().getPlayersInWorld(world);
        for (Object player : players) {
            Vote2Sleep.getInstance().getPlatformHelper().addPlayerToBossBar(bossBar, player);
        }
    }

    private void updateActionBar(Object world, int currentVotes, int requiredVotes) {
        if (!Vote2Sleep.getInstance().getConfigManager().getDisplaySettings().actionBar.enabled) {
            return;
        }

        if (currentVotes > 0) {
            String message = Vote2Sleep.getInstance().getTranslationManager().translate("vote2sleep.boss_bar_title", currentVotes, requiredVotes);
            List<Object> players = Vote2Sleep.getInstance().getPlatformHelper().getPlayersInWorld(world);

            for (Object player : players) {
                Vote2Sleep.getInstance().getPlatformHelper().sendActionBar(player, message);
            }
        }
    }

    public void playVoteEffects(Object world, Object voter) {
        playVoteSound(world);
        playVoteParticles(voter);
    }

    public void playSkipEffects(Object world) {
        playSkipSound(world);
        playSkipParticles(world);
        showSkipTitle(world);
    }

    private void playVoteSound(Object world) {
        if (!Vote2Sleep.getInstance().getConfigManager().getDisplaySettings().sounds.enabled) {
            return;
        }

        String sound = Vote2Sleep.getInstance().getConfigManager().getDisplaySettings().sounds.voteSound;
        List<Object> players = Vote2Sleep.getInstance().getPlatformHelper().getPlayersInWorld(world);

        for (Object player : players) {
            Vote2Sleep.getInstance().getPlatformHelper().playSound(player, sound, 1.0f, 1.0f);
        }
    }

    private void playSkipSound(Object world) {
        if (!Vote2Sleep.getInstance().getConfigManager().getDisplaySettings().sounds.enabled) {
            return;
        }

        String sound = Vote2Sleep.getInstance().getConfigManager().getDisplaySettings().sounds.skipSound;
        List<Object> players = Vote2Sleep.getInstance().getPlatformHelper().getPlayersInWorld(world);

        for (Object player : players) {
            Vote2Sleep.getInstance().getPlatformHelper().playSound(player, sound, 1.0f, 1.0f);
        }
    }

    private void playVoteParticles(Object voter) {
        double[] position = Vote2Sleep.getInstance().getPlatformHelper().getPlayerPosition(voter);
        Object world = Vote2Sleep.getInstance().getPlatformHelper().getPlayerWorld(voter);

        // Spawn happy villager particles around the voter
        Vote2Sleep.getInstance().getPlatformHelper().spawnParticles(world, "happy_villager",
                position[0], position[1] + 1, position[2], 10, 0.5, 0.5, 0.5, 0.1);
    }

    private void playSkipParticles(Object world) {
        List<Object> players = Vote2Sleep.getInstance().getPlatformHelper().getPlayersInWorld(world);

        for (Object player : players) {
            double[] position = Vote2Sleep.getInstance().getPlatformHelper().getPlayerPosition(player);

            // Spawn end rod particles above players
            Vote2Sleep.getInstance().getPlatformHelper().spawnParticles(world, "end_rod",
                    position[0], position[1] + 2, position[2], 20, 1.0, 1.0, 1.0, 0.1);
        }
    }

    private void showSkipTitle(Object world) {
        List<Object> players = Vote2Sleep.getInstance().getPlatformHelper().getPlayersInWorld(world);

        boolean isStormy = Vote2Sleep.getInstance().getPlatformHelper().isWorldStormy(world);
        String title = isStormy ?
                Vote2Sleep.getInstance().getTranslationManager().translate("vote2sleep.storm_skipped_title") :
                Vote2Sleep.getInstance().getTranslationManager().translate("vote2sleep.night_skipped_title");
        String subtitle = Vote2Sleep.getInstance().getTranslationManager().translate("vote2sleep.skip_subtitle");

        for (Object player : players) {
            Vote2Sleep.getInstance().getPlatformHelper().sendTitle(player, title, subtitle, 10, 70, 20);
        }
    }

    public void clearWorldVoteDisplay(String worldName) {
        Object bossBar = worldBossBars.get(worldName);
        if (bossBar != null) {
            Vote2Sleep.getInstance().getPlatformHelper().hideBossBar(bossBar);
            // Schedule removal after a delay
            scheduler.schedule(() -> {
                Object bar = worldBossBars.remove(worldName);
                if (bar != null) {
                    Vote2Sleep.getInstance().getPlatformHelper().removeBossBar(bar);
                }
            }, 3, TimeUnit.SECONDS);
        }
    }

    private void hideBossBarIfEmpty(String worldName) {
        Object bossBar = worldBossBars.get(worldName);
        if (bossBar != null) {
            // Check if there are still votes
            Object world = Vote2Sleep.getInstance().getPlatformHelper().getWorldByName(worldName);
            if (world != null) {
                int currentVotes = Vote2Sleep.getInstance().getVoteManager().getVoteStatus(world).get("current");
                if (currentVotes == 0) {
                    Vote2Sleep.getInstance().getPlatformHelper().hideBossBar(bossBar);
                }
            }
        }
    }

    public void hideWorldBossBar(String worldName) {
        Object bossBar = worldBossBars.get(worldName);
        if (bossBar != null) {
            Vote2Sleep.getInstance().getPlatformHelper().hideBossBar(bossBar);
        }
    }

    public void removeWorldBossBar(String worldName) {
        Object bossBar = worldBossBars.remove(worldName);
        if (bossBar != null) {
            Vote2Sleep.getInstance().getPlatformHelper().removeBossBar(bossBar);
        }
    }

    // Public methods for EventManager access
    public Object getWorldBossBar(String worldName) {
        return worldBossBars.get(worldName);
    }

    public void addPlayerToWorldBossBar(String worldName, Object player) {
        Object bossBar = worldBossBars.get(worldName);
        if (bossBar != null) {
            Vote2Sleep.getInstance().getPlatformHelper().addPlayerToBossBar(bossBar, player);
        }
    }

    public void removePlayerFromWorldBossBar(String worldName, Object player) {
        Object bossBar = worldBossBars.get(worldName);
        if (bossBar != null) {
            Vote2Sleep.getInstance().getPlatformHelper().removePlayerFromBossBar(bossBar, player);
        }
    }
}