package com.github.k1ritoz.vote2sleep.managers;

import com.github.k1ritoz.vote2sleep.Vote2Sleep;
import com.github.k1ritoz.vote2sleep.events.SleepVoteEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class EventManager {
    private final List<Consumer<SleepVoteEvent>> voteEventHandlers = new ArrayList<>();

    public void initialize() {
        Vote2Sleep.getInstance().getLogger().info("Event Manager initialized");
    }

    public void shutdown() {
        voteEventHandlers.clear();
    }

    public void registerVoteEventHandler(Consumer<SleepVoteEvent> handler) {
        voteEventHandlers.add(handler);
    }

    public void fireVoteEvent(SleepVoteEvent event) {
        for (Consumer<SleepVoteEvent> handler : voteEventHandlers) {
            try {
                handler.accept(event);
            } catch (Exception e) {
                Vote2Sleep.getInstance().getLogger().error("Error handling vote event", e);
            }
        }
    }

    public void handlePlayerJoin(Object player) {
        // Add to boss bars in their world
        Object world = Vote2Sleep.getInstance().getPlatformHelper().getPlayerWorld(player);
        String worldName = Vote2Sleep.getInstance().getPlatformHelper().getWorldName(world);

        // Delay to ensure player is fully loaded
        Vote2Sleep.getInstance().getPlatformHelper().runTaskLater(() -> {
            Vote2Sleep.getInstance().getDisplayManager().addPlayerToWorldBossBar(worldName, player);
        }, 20); // 1 second delay
    }

    public void handlePlayerLeave(Object player) {
        // Remove their vote if they have one
        if (Vote2Sleep.getInstance().getVoteManager().hasPlayerVoted(player)) {
            Object world = Vote2Sleep.getInstance().getPlatformHelper().getPlayerWorld(player);
            Vote2Sleep.getInstance().getVoteManager().removeSleepVote(player, world);
        }
    }


    public void handlePlayerWorldChange(Object player, Object fromWorld, Object toWorld) {
        // Remove vote from old world
        Vote2Sleep.getInstance().getVoteManager().removeSleepVote(player, fromWorld);

        // Update boss bar membership
        String fromWorldName = Vote2Sleep.getInstance().getPlatformHelper().getWorldName(fromWorld);
        String toWorldName = Vote2Sleep.getInstance().getPlatformHelper().getWorldName(toWorld);

        Vote2Sleep.getInstance().getDisplayManager().removePlayerFromWorldBossBar(fromWorldName, player);
        Vote2Sleep.getInstance().getDisplayManager().addPlayerToWorldBossBar(toWorldName, player);
    }

    public void handlePlayerSleep(Object player) {
        Object world = Vote2Sleep.getInstance().getPlatformHelper().getPlayerWorld(player);
        Vote2Sleep.getInstance().getVoteManager().startSleepVote(player, world);
    }

    public void handlePlayerWakeUp(Object player) {
        Object world = Vote2Sleep.getInstance().getPlatformHelper().getPlayerWorld(player);
        Vote2Sleep.getInstance().getVoteManager().removeSleepVote(player, world);
    }

    public void handleWeatherChange(Object world, boolean raining, boolean thundering) {
        // Clear votes if weather clears during day
        if (!raining && !thundering) {
            long worldTime = Vote2Sleep.getInstance().getPlatformHelper().getWorldTime(world);
            if (!com.github.k1ritoz.vote2sleep.utils.TimeUtils.isNight(worldTime)) {
                String worldName = Vote2Sleep.getInstance().getPlatformHelper().getWorldName(world);
                Vote2Sleep.getInstance().getVoteManager().clearVotes(world);

                List<Object> players = Vote2Sleep.getInstance().getPlatformHelper().getPlayersInWorld(world);
                String message = Vote2Sleep.getInstance().getTranslationManager().translate("vote2sleep.weather_cleared");
                String prefix = Vote2Sleep.getInstance().getTranslationManager().translate("vote2sleep.prefix");

                for (Object player : players) {
                    Vote2Sleep.getInstance().getPlatformHelper().sendMessage(player, prefix + message);
                }
            }
        }
    }
}