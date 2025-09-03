package com.github.k1ritoz.vote2sleep.api;

import com.github.k1ritoz.vote2sleep.Vote2Sleep;
import com.github.k1ritoz.vote2sleep.events.SleepVoteEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Public API for Vote2Sleep mod
 * Provides access to core functionality for other mods to interact with
 */
public class Vote2SleepAPI {

    private static Vote2SleepAPI instance;

    private Vote2SleepAPI() {
        // Private constructor for singleton
    }

    /**
     * Get the singleton instance of the API
     * @return Vote2SleepAPI instance
     */
    public static Vote2SleepAPI getInstance() {
        if (instance == null) {
            instance = new Vote2SleepAPI();
        }
        return instance;
    }

    /**
     * Check if Vote2Sleep is initialized and ready
     * @return true if initialized
     */
    public boolean isInitialized() {
        return Vote2Sleep.getInstance() != null;
    }

    /**
     * Get the current vote status for a world
     * @param world The world object
     * @return Map containing "current" and "required" vote counts
     */
    public Map<String, Integer> getVoteStatus(Object world) {
        if (!isInitialized()) {
            Map<String, Integer> map = new HashMap<>();
            map.put("current", 0);
            map.put("required", 0);
            return map;
        }
        return Vote2Sleep.getInstance().getVoteManager().getVoteStatus(world);
    }

    /**
     * Check if a player has voted in their current world
     * @param player The player object
     * @return true if the player has voted
     */
    public boolean hasPlayerVoted(Object player) {
        if (!isInitialized()) return false;
        return Vote2Sleep.getInstance().getVoteManager().hasPlayerVoted(player);
    }

    /**
     * Start a sleep vote for a player
     * @param player The player starting the vote
     * @param world The world where the vote is happening
     * @return true if the vote was started successfully
     */
    public boolean startSleepVote(Object player, Object world) {
        if (!isInitialized()) return false;
        return Vote2Sleep.getInstance().getVoteManager().startSleepVote(player, world);
    }

    /**
     * Remove a player's sleep vote
     * @param player The player whose vote to remove
     * @param world The world where the vote is happening
     */
    public void removeSleepVote(Object player, Object world) {
        if (!isInitialized()) return;
        Vote2Sleep.getInstance().getVoteManager().removeSleepVote(player, world);
    }

    /**
     * Clear all votes in a world
     * @param world The world to clear votes from
     */
    public void clearVotes(Object world) {
        if (!isInitialized()) return;
        Vote2Sleep.getInstance().getVoteManager().clearVotes(world);
    }

    /**
     * Register a custom vote event handler
     * @param handler The handler function to register
     */
    public void registerVoteEventHandler(Consumer<SleepVoteEvent> handler) {
        if (!isInitialized()) return;
        Vote2Sleep.getInstance().getEventManager().registerVoteEventHandler(handler);
    }

    /**
     * Get the current configuration
     * @return ConfigManager instance
     */
    public Object getConfigManager() {
        if (!isInitialized()) return null;
        return Vote2Sleep.getInstance().getConfigManager();
    }

    /**
     * Get the translation manager
     * @return TranslationManager instance
     */
    public Object getTranslationManager() {
        if (!isInitialized()) return null;
        return Vote2Sleep.getInstance().getTranslationManager();
    }

    /**
     * Get the permission manager
     * @return PermissionManager instance
     */
    public Object getPermissionManager() {
        if (!isInitialized()) return null;
        return Vote2Sleep.getInstance().getPermissionManager();
    }

    /**
     * Reload the configuration
     * @return true if reload was successful
     */
    public boolean reloadConfiguration() {
        if (!isInitialized()) return false;
        try {
            Vote2Sleep.getInstance().getConfigManager().load();
            Vote2Sleep.getInstance().getTranslationManager().load();
            return true;
        } catch (Exception e) {
            Vote2Sleep.getInstance().getLogger().error("Failed to reload configuration via API", e);
            return false;
        }
    }

    /**
     * Get the mod version
     * @return Version string
     */
    public String getVersion() {
        return Vote2Sleep.VERSION;
    }

    /**
     * Get the mod ID
     * @return Mod ID string
     */
    public String getModId() {
        return Vote2Sleep.MOD_ID;
    }

    /**
     * Get the mod name
     * @return Mod name string
     */
    public String getModName() {
        return Vote2Sleep.MOD_NAME;
    }
}