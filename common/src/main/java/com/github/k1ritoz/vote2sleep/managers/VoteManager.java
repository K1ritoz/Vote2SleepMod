package com.github.k1ritoz.vote2sleep.managers;

import com.github.k1ritoz.vote2sleep.Vote2Sleep;
import com.github.k1ritoz.vote2sleep.data.SleepVote;
import com.github.k1ritoz.vote2sleep.data.WorldData;
import com.github.k1ritoz.vote2sleep.events.SleepVoteEvent;
import com.github.k1ritoz.vote2sleep.utils.TimeUtils;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class VoteManager {
    private final Map<String, WorldData> worldData = new ConcurrentHashMap<>();
    private final Map<String, ScheduledFuture<?>> timeoutTasks = new ConcurrentHashMap<>();
    private final Map<String, ScheduledFuture<?>> countdownTasks = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);

    public void initialize() {
        Vote2Sleep.getInstance().getLogger().info("Vote Manager initialized");
    }

    public void shutdown() {
        // Cancel all scheduled tasks
        timeoutTasks.values().forEach(task -> task.cancel(false));
        countdownTasks.values().forEach(task -> task.cancel(false));
        timeoutTasks.clear();
        countdownTasks.clear();

        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
        }
        worldData.clear();
    }

    public boolean startSleepVote(Object player, Object world) {
        String worldName = Vote2Sleep.getInstance().getPlatformHelper().getWorldName(world);
        String playerName = Vote2Sleep.getInstance().getPlatformHelper().getPlayerName(player);
        UUID playerUuid = Vote2Sleep.getInstance().getPlatformHelper().getPlayerUUID(player);

        // Check if world is enabled
        if (!Vote2Sleep.getInstance().getConfigManager().isWorldEnabled(worldName)) {
            sendMessage(player, "vote2sleep.world_not_enabled");
            return false;
        }

        // Check if player is exempt
        if (isPlayerExempt(player)) {
            sendMessage(player, "vote2sleep.player_exempt");
            return false;
        }

        // Check if sleeping is possible
        if (!canSleep(world, worldName)) {
            sendMessage(player, "vote2sleep.cannot_sleep_now");
            return false;
        }

        WorldData data = getOrCreateWorldData(worldName);

        // Check if player already voted
        if (data.hasPlayerVoted(playerUuid)) {
            sendMessage(player, "vote2sleep.already_voted");
            return false;
        }

        // Check minimum players
        List<Object> eligiblePlayers = getEligiblePlayers(world);
        if (eligiblePlayers.size() < Vote2Sleep.getInstance().getConfigManager().getMinimumPlayers(worldName)) {
            sendMessage(player, "vote2sleep.insufficient_players");
            return false;
        }

        // Create vote
        SleepVote vote = new SleepVote(
                playerUuid,
                playerName,
                System.currentTimeMillis(),
                Vote2Sleep.getInstance().getPlatformHelper().getPlayerPosition(player)
        );

        // Fire event
        SleepVoteEvent event = new SleepVoteEvent(player, world, vote);
        Vote2Sleep.getInstance().getEventManager().fireVoteEvent(event);
        if (event.isCancelled()) {
            return false;
        }

        // Add vote
        data.addVote(vote);

        // Play vote effects
        Vote2Sleep.getInstance().getDisplayManager().playVoteEffects(world, player);

        // Update displays
        updateVoteDisplay(world);

        // Check if requirements are met
        if (areRequirementsMet(world, worldName)) {
            scheduleNightSkip(world);
        } else {
            scheduleVoteTimeout(world);
        }

        return true;
    }

    public void removeSleepVote(Object player, Object world) {
        String worldName = Vote2Sleep.getInstance().getPlatformHelper().getWorldName(world);
        UUID playerUuid = Vote2Sleep.getInstance().getPlatformHelper().getPlayerUUID(player);

        WorldData data = worldData.get(worldName);
        if (data != null && data.hasPlayerVoted(playerUuid)) {
            data.removeVote(playerUuid);
            updateVoteDisplay(world);

            // If no votes left, clear boss bar
            if (data.getVoteCount() == 0) {
                Vote2Sleep.getInstance().getDisplayManager().clearWorldVoteDisplay(worldName);
                cancelScheduledTasks(worldName);
            }

            sendMessage(player, "vote2sleep.vote_removed");
        }
    }

    /**
     * Improved exempt check logic
     * OP players are NOT automatically exempt unless they have explicit exempt permission
     */
    private boolean isPlayerExempt(Object player) {
        // Check explicit exempt permission first (this is the primary check)
        if (Vote2Sleep.getInstance().getPermissionManager().hasExemptPermission(player)) {
            return true;
        }

        // Check game mode exemption
        String gameMode = Vote2Sleep.getInstance().getPlatformHelper().getPlayerGameMode(player);
        if (Vote2Sleep.getInstance().getConfigManager().getAdvancedSettings().exemptGameModes.contains(gameMode)) {
            return true;
        }

        // Check additional exempt permissions (explicit only, never OP inheritance)
        for (String permission : Vote2Sleep.getInstance().getConfigManager().getAdvancedSettings().exemptPermissions) {
            // Already handled "vote2sleep.exempt" above
            if ("vote2sleep.exempt".equals(permission)) {
                continue;
            }

            // Only respect explicit permission from platform
            Boolean platformResult = Vote2Sleep.getInstance().getPlatformHelper().hasPermission(player, permission);
            if (platformResult != null && platformResult) {
                return true;
            }
        }

        return false;
    }

    private boolean canSleep(Object world, String worldName) {
        boolean isNight = TimeUtils.isNight(Vote2Sleep.getInstance().getPlatformHelper().getWorldTime(world));
        boolean isStormy = Vote2Sleep.getInstance().getPlatformHelper().isWorldStormy(world);

        return (isNight && Vote2Sleep.getInstance().getConfigManager().isNightSkipAllowed(worldName)) ||
                (isStormy && Vote2Sleep.getInstance().getConfigManager().isStormSkipAllowed(worldName));
    }

    private boolean areRequirementsMet(Object world, String worldName) {
        WorldData data = worldData.get(worldName);
        if (data == null) return false;

        int currentVotes = data.getVoteCount();
        int requiredVotes = getRequiredVotes(world, worldName);

        return currentVotes >= requiredVotes;
    }

    private int getRequiredVotes(Object world, String worldName) {
        List<Object> eligiblePlayers = getEligiblePlayers(world);
        int onlineCount = eligiblePlayers.size();

        double percentage = Vote2Sleep.getInstance().getConfigManager().getVotePercentage(worldName);
        int required = (int) Math.ceil(onlineCount * percentage);

        int minimum = Vote2Sleep.getInstance().getConfigManager().getMinimumPlayers(worldName);
        int maximum = Vote2Sleep.getInstance().getConfigManager().getMaximumPlayers(worldName);

        required = Math.max(required, minimum);
        if (maximum > 0) {
            required = Math.min(required, maximum);
        }

        return Math.min(required, onlineCount);
    }

    private List<Object> getEligiblePlayers(Object world) {
        List<Object> allPlayers = Vote2Sleep.getInstance().getPlatformHelper().getPlayersInWorld(world);
        List<Object> eligible = new ArrayList<>();

        for (Object player : allPlayers) {
            if (!isPlayerExempt(player)) {
                eligible.add(player);
            }
        }

        return eligible;
    }

    private void scheduleNightSkip(Object world) {
        String worldName = Vote2Sleep.getInstance().getPlatformHelper().getWorldName(world);
        int delay = Vote2Sleep.getInstance().getConfigManager().getSkipDelaySeconds();

        // Cancel any existing tasks for this world
        cancelScheduledTasks(worldName);

        // Send countdown message
        sendWorldMessage(world, "vote2sleep.skip_countdown", delay);

        ScheduledFuture<?> countdownTask = scheduler.schedule(() -> {
            if (areRequirementsMet(world, worldName)) {
                executeNightSkip(world);
            }
        }, delay, TimeUnit.SECONDS);

        countdownTasks.put(worldName, countdownTask);
    }

    private void scheduleVoteTimeout(Object world) {
        String worldName = Vote2Sleep.getInstance().getPlatformHelper().getWorldName(world);
        int timeout = Vote2Sleep.getInstance().getConfigManager().getVoteTimeoutSeconds();

        // Cancel any existing timeout for this world
        ScheduledFuture<?> existingTimeout = timeoutTasks.get(worldName);
        if (existingTimeout != null) {
            existingTimeout.cancel(false);
        }

        ScheduledFuture<?> timeoutTask = scheduler.schedule(() -> {
            clearVotes(worldName);
            sendWorldMessage(world, "vote2sleep.vote_timeout");
            Vote2Sleep.getInstance().getDisplayManager().clearWorldVoteDisplay(worldName);
        }, timeout, TimeUnit.SECONDS);

        timeoutTasks.put(worldName, timeoutTask);
    }

    private void executeNightSkip(Object world) {
        String worldName = Vote2Sleep.getInstance().getPlatformHelper().getWorldName(world);
        WorldData data = worldData.get(worldName);

        if (data == null) return;

        // Cancel any scheduled tasks
        cancelScheduledTasks(worldName);

        // Perform skip actions
        Vote2Sleep.getInstance().getPlatformHelper().skipNight(world);

        if (Vote2Sleep.getInstance().getConfigManager().shouldClearWeather()) {
            Vote2Sleep.getInstance().getPlatformHelper().clearWeather(world);
        }

        // Handle player effects
        for (SleepVote vote : data.getVotes().values()) {
            Object player = Vote2Sleep.getInstance().getPlatformHelper().getPlayerByUUID(vote.getPlayerUuid());
            if (player != null) {
                if (Vote2Sleep.getInstance().getConfigManager().shouldHealPlayers()) {
                    Vote2Sleep.getInstance().getPlatformHelper().healPlayer(player);
                }
                if (Vote2Sleep.getInstance().getConfigManager().shouldFeedPlayers()) {
                    Vote2Sleep.getInstance().getPlatformHelper().feedPlayer(player);
                }
                if (Vote2Sleep.getInstance().getConfigManager().shouldResetStatistics()) {
                    Vote2Sleep.getInstance().getPlatformHelper().resetPlayerSleepStatistics(player);
                }
            }
        }

        // Send success message and play effects
        boolean isStormy = Vote2Sleep.getInstance().getPlatformHelper().isWorldStormy(world);
        if (isStormy) {
            sendWorldMessage(world, "vote2sleep.storm_skipped");
        } else {
            sendWorldMessage(world, "vote2sleep.night_skipped");
        }

        Vote2Sleep.getInstance().getDisplayManager().playSkipEffects(world);

        // Update last skip time
        data.setLastSkipTime(System.currentTimeMillis());

        // Clear votes and displays
        clearVotes(worldName);
        Vote2Sleep.getInstance().getDisplayManager().clearWorldVoteDisplay(worldName);
    }

    private void updateVoteDisplay(Object world) {
        String worldName = Vote2Sleep.getInstance().getPlatformHelper().getWorldName(world);

        int current = getCurrentVotes(world);
        int required = getRequiredVotes(world, worldName);

        Vote2Sleep.getInstance().getDisplayManager().updateVoteDisplay(world, current, required);

        // Send vote message only if chat is enabled
        if (Vote2Sleep.getInstance().getConfigManager().getDisplaySettings().chat.enabled) {
            int remaining = required - current;
            sendWorldMessage(world, "vote2sleep.vote_cast", current, required, remaining);
        }
    }

    private int getCurrentVotes(Object world) {
        String worldName = Vote2Sleep.getInstance().getPlatformHelper().getWorldName(world);
        WorldData data = worldData.get(worldName);
        return data != null ? data.getVoteCount() : 0;
    }

    private WorldData getOrCreateWorldData(String worldName) {
        return worldData.computeIfAbsent(worldName, k -> new WorldData());
    }

    private void clearVotes(String worldName) {
        worldData.remove(worldName);
        cancelScheduledTasks(worldName);
    }

    private void cancelScheduledTasks(String worldName) {
        ScheduledFuture<?> timeoutTask = timeoutTasks.remove(worldName);
        if (timeoutTask != null) {
            timeoutTask.cancel(false);
        }

        ScheduledFuture<?> countdownTask = countdownTasks.remove(worldName);
        if (countdownTask != null) {
            countdownTask.cancel(false);
        }
    }

    public void clearVotes(Object world) {
        String worldName = Vote2Sleep.getInstance().getPlatformHelper().getWorldName(world);
        clearVotes(worldName);
        Vote2Sleep.getInstance().getDisplayManager().clearWorldVoteDisplay(worldName);
    }

    // Helper methods
    private void sendMessage(Object player, String key, Object... args) {
        String message = Vote2Sleep.getInstance().getTranslationManager().translate(key, args);
        String prefix = Vote2Sleep.getInstance().getTranslationManager().translate("vote2sleep.prefix");
        Vote2Sleep.getInstance().getPlatformHelper().sendMessage(player, prefix + message);
    }

    private void sendWorldMessage(Object world, String key, Object... args) {
        List<Object> players = Vote2Sleep.getInstance().getPlatformHelper().getPlayersInWorld(world);
        for (Object player : players) {
            sendMessage(player, key, args);
        }
    }

    // Public API methods
    public boolean hasPlayerVoted(Object player) {
        Object world = Vote2Sleep.getInstance().getPlatformHelper().getPlayerWorld(player);
        String worldName = Vote2Sleep.getInstance().getPlatformHelper().getWorldName(world);
        UUID playerUuid = Vote2Sleep.getInstance().getPlatformHelper().getPlayerUUID(player);

        WorldData data = worldData.get(worldName);
        return data != null && data.hasPlayerVoted(playerUuid);
    }

    public Map<String, Integer> getVoteStatus(Object world) {
        String worldName = Vote2Sleep.getInstance().getPlatformHelper().getWorldName(world);
        Map<String, Integer> status = new HashMap<>();
        status.put("current", getCurrentVotes(world));
        status.put("required", getRequiredVotes(world, worldName));
        return status;
    }
}