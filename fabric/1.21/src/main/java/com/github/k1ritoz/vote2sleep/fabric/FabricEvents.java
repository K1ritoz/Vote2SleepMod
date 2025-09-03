package com.github.k1ritoz.vote2sleep.fabric;

import com.github.k1ritoz.vote2sleep.Vote2Sleep;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

/**
 * Fabric event registration and handling for MC 1.21
 * Enhanced with 1.21 event system improvements and better error handling
 */
public class FabricEvents {

    public static void register() {
        // Player connection events
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            try {
                // Add slight delay to ensure player is fully loaded in 1.21
                Vote2Sleep.getInstance().getPlatformHelper().runTaskLater(() -> {
                    Vote2Sleep.getInstance().getEventManager().handlePlayerJoin(handler.player);
                }, 10); // 0.5 second delay
            } catch (Exception e) {
                Vote2Sleep.getInstance().getLogger().error("Error handling player join event", e);
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            try {
                Vote2Sleep.getInstance().getEventManager().handlePlayerLeave(handler.player);
            } catch (Exception e) {
                Vote2Sleep.getInstance().getLogger().error("Error handling player leave event", e);
            }
        });

        // Enhanced bed interaction event for 1.21 with better block state handling
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!world.isClient && player instanceof ServerPlayerEntity serverPlayer) {
                try {
                    BlockPos pos = hitResult.getBlockPos();
                    BlockState state = world.getBlockState(pos);

                    // Check if player is interacting with a bed
                    if (state.getBlock() instanceof BedBlock) {
                        if (Vote2Sleep.getInstance().getConfigManager().getAdvancedSettings().bedInteraction) {
                            // Enhanced bed interaction with better validation
                            boolean canVote = canStartVoteFromBed(serverPlayer, world);
                            if (canVote) {
                                boolean voteStarted = Vote2Sleep.getInstance().getVoteManager()
                                        .startSleepVote(serverPlayer, world);
                                if (voteStarted) {
                                    // Cancel the bed interaction to prevent normal sleep
                                    return ActionResult.SUCCESS;
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    Vote2Sleep.getInstance().getLogger().error("Error handling bed interaction", e);
                }
            }
            return ActionResult.PASS;
        });

        // Enhanced server player events for 1.21
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            try {
                // Enhanced respawn handling with longer delay for 1.21 stability
                Vote2Sleep.getInstance().getPlatformHelper().runTaskLater(() -> {
                    Vote2Sleep.getInstance().getEventManager().handlePlayerJoin(newPlayer);
                }, 30); // 1.5 second delay for full respawn completion
            } catch (Exception e) {
                Vote2Sleep.getInstance().getLogger().error("Error handling player respawn event", e);
            }
        });

        // Enhanced dimension/world change event for 1.21
        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
            try {
                // Enhanced world change detection for 1.21.x
                if (oldPlayer.getWorld() != newPlayer.getWorld()) {
                    Vote2Sleep.getInstance().getPlatformHelper().runTaskLater(() -> {
                        try {
                            Vote2Sleep.getInstance().getEventManager().handlePlayerWorldChange(
                                    newPlayer, oldPlayer.getWorld(), newPlayer.getWorld());
                        } catch (Exception e) {
                            Vote2Sleep.getInstance().getLogger().error("Error handling world change", e);
                        }
                    }, 15); // Moderate delay for world transition completion
                }
            } catch (Exception e) {
                Vote2Sleep.getInstance().getLogger().error("Error in player copy event", e);
            }
        });
    }

    /**
     * Enhanced bed vote validation for 1.21
     */
    private static boolean canStartVoteFromBed(ServerPlayerEntity player, Object world) {
        try {
            // Check if world is enabled for voting
            String worldName = Vote2Sleep.getInstance().getPlatformHelper().getWorldName(world);
            if (!Vote2Sleep.getInstance().getConfigManager().isWorldEnabled(worldName)) {
                return false;
            }

            // Check if player has permission to vote
            if (!Vote2Sleep.getInstance().getPermissionManager().hasPermission(player, "vote2sleep.use")) {
                return false;
            }

            // Check if player is exempt (using the fixed logic)
            if (Vote2Sleep.getInstance().getPermissionManager().hasExemptPermission(player)) {
                return false;
            }

            // Check if it's night/stormy (time to sleep)
            long worldTime = Vote2Sleep.getInstance().getPlatformHelper().getWorldTime(world);
            boolean isNight = com.github.k1ritoz.vote2sleep.utils.TimeUtils.isNight(worldTime);
            boolean isStormy = Vote2Sleep.getInstance().getPlatformHelper().isWorldStormy(world);

            boolean canSleepNight = isNight && Vote2Sleep.getInstance().getConfigManager().isNightSkipAllowed(worldName);
            boolean canSleepStorm = isStormy && Vote2Sleep.getInstance().getConfigManager().isStormSkipAllowed(worldName);

            return canSleepNight || canSleepStorm;

        } catch (Exception e) {
            Vote2Sleep.getInstance().getLogger().error("Error validating bed vote", e);
            return false;
        }
    }
}