package com.github.k1ritoz.vote2sleep.commands;

import com.github.k1ritoz.vote2sleep.Vote2Sleep;
import com.github.k1ritoz.vote2sleep.utils.TimeUtils;

import java.util.Map;

/**
 * Common command handler logic for all platforms
 * Platform-specific implementations should delegate to these methods
 */
public class CommandHandler {

    /**
     * Handle the main vote command
     * @param player The player executing the command
     * @return Command result code (1 = success, 0 = failure)
     */
    public static int handleVoteCommand(Object player) {
        if (player == null) {
            return 0;
        }

        // Check permission
        if (!Vote2Sleep.getInstance().getPermissionManager().hasPermission(player, "vote2sleep.use")) {
            sendMessage(player, "vote2sleep.no_permission");
            return 0;
        }

        Object world = Vote2Sleep.getInstance().getPlatformHelper().getPlayerWorld(player);
        String worldName = Vote2Sleep.getInstance().getPlatformHelper().getWorldName(world);

        // Check if world is enabled
        if (!Vote2Sleep.getInstance().getConfigManager().isWorldEnabled(worldName)) {
            sendMessage(player, "vote2sleep.world_not_enabled");
            return 0;
        }

        boolean success = Vote2Sleep.getInstance().getVoteManager().startSleepVote(player, world);
        return success ? 1 : 0;
    }

    /**
     * Handle the status command
     * @param player The player executing the command
     * @return Command result code (1 = success, 0 = failure)
     */
    public static int handleStatusCommand(Object player) {
        if (player == null) {
            return 0;
        }

        // Check permission
        if (!Vote2Sleep.getInstance().getPermissionManager().hasPermission(player, "vote2sleep.status")) {
            sendMessage(player, "vote2sleep.no_permission");
            return 0;
        }

        Object world = Vote2Sleep.getInstance().getPlatformHelper().getPlayerWorld(player);
        String worldName = Vote2Sleep.getInstance().getPlatformHelper().getWorldName(world);

        // Check if world is enabled
        if (!Vote2Sleep.getInstance().getConfigManager().isWorldEnabled(worldName)) {
            sendMessage(player, "vote2sleep.world_not_enabled");
            return 0;
        }

        Map<String, Integer> status = Vote2Sleep.getInstance().getVoteManager().getVoteStatus(world);
        boolean hasVoted = Vote2Sleep.getInstance().getVoteManager().hasPlayerVoted(player);

        long worldTime = Vote2Sleep.getInstance().getPlatformHelper().getWorldTime(world);
        String formattedTime = TimeUtils.formatTime(worldTime);
        boolean isStormy = Vote2Sleep.getInstance().getPlatformHelper().isWorldStormy(world);
        boolean canSleep = canPlayerSleep(world, worldName);

        int current = status.get("current");
        int required = status.get("required");
        int progress = required > 0 ? (current * 100) / required : 0;

        String weather = getWeatherString(worldTime, isStormy);
        String yesNo = hasVoted ?
                Vote2Sleep.getInstance().getTranslationManager().translate("vote2sleep.status_yes") :
                Vote2Sleep.getInstance().getTranslationManager().translate("vote2sleep.status_no");
        String canSleepStr = canSleep ?
                Vote2Sleep.getInstance().getTranslationManager().translate("vote2sleep.status_yes") :
                Vote2Sleep.getInstance().getTranslationManager().translate("vote2sleep.status_no");

        // Send status messages
        sendMessage(player, "vote2sleep.status.header");
        sendMessage(player, "vote2sleep.status.world", worldName);
        sendMessage(player, "vote2sleep.status.current_votes", current, required);
        sendMessage(player, "vote2sleep.status.you_voted", yesNo);
        sendMessage(player, "vote2sleep.status.can_sleep", canSleepStr);
        sendMessage(player, "vote2sleep.status.progress", progress);
        sendMessage(player, "vote2sleep.status.time", formattedTime);
        sendMessage(player, "vote2sleep.status.weather", weather);

        // Debug info for ops/admins
        if (Vote2Sleep.getInstance().getConfigManager().getAdvancedSettings().debugMode &&
                Vote2Sleep.getInstance().getPermissionManager().hasPermissionOrOp(player, "vote2sleep.admin")) {
        }

        return 1;
    }

    /**
     * Handle the help command
     * @param commandSource The command source (player or console)
     * @return Command result code (1 = success, 0 = failure)
     */
    public static int handleHelpCommand(Object commandSource) {
        // Check permission
        if (commandSource != null && !Vote2Sleep.getInstance().getPermissionManager().hasPermission(commandSource, "vote2sleep.help")) {
            sendMessage(commandSource, "vote2sleep.no_permission");
            return 0;
        }

        sendMessage(commandSource, "vote2sleep.help.header");
        sendMessage(commandSource, "vote2sleep.help.description");
        sendMessage(commandSource, "vote2sleep.help.vote");
        sendMessage(commandSource, "vote2sleep.help.vote_alt");
        sendMessage(commandSource, "vote2sleep.help.status");
        sendMessage(commandSource, "vote2sleep.help.help");

        // Show bed interaction info if enabled
        if (Vote2Sleep.getInstance().getConfigManager().getAdvancedSettings().bedInteraction) {
            sendMessage(commandSource, "vote2sleep.help.bed_interaction");
        }

        // Show admin commands if has permission
        if (commandSource != null && Vote2Sleep.getInstance().getPermissionManager().hasPermissionOrOp(commandSource, "vote2sleep.admin")) {
            sendMessage(commandSource, "vote2sleep.help.reload");
            sendMessage(commandSource, "vote2sleep.help.enable");
        }

        return 1;
    }

    /**
     * Handle the reload command
     * @param commandSource The command source (player or console)
     * @return Command result code (1 = success, 0 = failure)
     */
    public static int handleReloadCommand(Object commandSource) {
        // Check permission
        if (commandSource != null && !Vote2Sleep.getInstance().getPermissionManager().hasPermissionOrOp(commandSource, "vote2sleep.reload")) {
            sendMessage(commandSource, "vote2sleep.no_permission");
            return 0;
        }

        try {
            Vote2Sleep.getInstance().getConfigManager().load();
            Vote2Sleep.getInstance().getTranslationManager().load();
            sendMessage(commandSource, "vote2sleep.reload_success");
            return 1;
        } catch (Exception e) {
            Vote2Sleep.getInstance().getLogger().error("Failed to reload configuration", e);
            sendMessage(commandSource, "vote2sleep.reload_failed");
            return 0;
        }
    }

    /**
     * Handle the enable command to enable/disable worlds
     * @param commandSource The command source (player or console)
     * @param worldName The world name to enable/disable
     * @return Command result code (1 = success, 0 = failure)
     */
    public static int handleEnableCommand(Object commandSource, String worldName) {
        // Check permission
        if (commandSource != null && !Vote2Sleep.getInstance().getPermissionManager().hasPermissionOrOp(commandSource, "vote2sleep.admin")) {
            sendMessage(commandSource, "vote2sleep.no_permission");
            return 0;
        }

        try {
            // Check if world exists (if player provided, use their current world)
            if ("current".equalsIgnoreCase(worldName) && commandSource != null) {
                Object world = Vote2Sleep.getInstance().getPlatformHelper().getPlayerWorld(commandSource);
                if (world != null) {
                    worldName = Vote2Sleep.getInstance().getPlatformHelper().getWorldName(world);
                } else {
                    sendMessage(commandSource, "vote2sleep.enable.no_current_world");
                    return 0;
                }
            }

            // Toggle world enabled status
            boolean currentStatus = Vote2Sleep.getInstance().getConfigManager().isWorldEnabled(worldName);
            Vote2Sleep.getInstance().getConfigManager().setWorldEnabled(worldName, !currentStatus);
            Vote2Sleep.getInstance().getConfigManager().save();

            String statusKey = !currentStatus ? "vote2sleep.enable.enabled" : "vote2sleep.enable.disabled";
            sendMessage(commandSource, statusKey, worldName);

            return 1;
        } catch (Exception e) {
            Vote2Sleep.getInstance().getLogger().error("Failed to toggle world enable status", e);
            sendMessage(commandSource, "vote2sleep.enable.failed", worldName);
            return 0;
        }
    }

    /**
     * Handle unknown subcommands
     * @param commandSource The command source
     * @return Command result code (always 0)
     */
    public static int handleUnknownCommand(Object commandSource) {
        sendMessage(commandSource, "vote2sleep.command_not_found");
        return 0;
    }

    // Helper methods

    private static boolean canPlayerSleep(Object world, String worldName) {
        long worldTime = Vote2Sleep.getInstance().getPlatformHelper().getWorldTime(world);
        boolean isNight = TimeUtils.isNight(worldTime);
        boolean isStormy = Vote2Sleep.getInstance().getPlatformHelper().isWorldStormy(world);

        return (isNight && Vote2Sleep.getInstance().getConfigManager().isNightSkipAllowed(worldName)) ||
                (isStormy && Vote2Sleep.getInstance().getConfigManager().isStormSkipAllowed(worldName));
    }

    private static String getWeatherString(long worldTime, boolean isStormy) {
        if (isStormy) {
            return Vote2Sleep.getInstance().getTranslationManager().translate("vote2sleep.weather_storm");
        } else if (TimeUtils.isNight(worldTime)) {
            return Vote2Sleep.getInstance().getTranslationManager().translate("vote2sleep.weather_clear");
        } else {
            return Vote2Sleep.getInstance().getTranslationManager().translate("vote2sleep.weather_clear");
        }
    }

    private static void sendMessage(Object target, String key, Object... args) {
        if (target == null) {
            // Console message - log instead
            String message = Vote2Sleep.getInstance().getTranslationManager().translate(key, args);
            Vote2Sleep.getInstance().getLogger().info(message);
            return;
        }

        String message = Vote2Sleep.getInstance().getTranslationManager().translate(key, args);
        String prefix = Vote2Sleep.getInstance().getTranslationManager().translate("vote2sleep.prefix");
        Vote2Sleep.getInstance().getPlatformHelper().sendMessage(target, prefix + message);
    }
}