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
 * Fabric event registration and handling for MC 1.20
 * Updated for 1.20.x event system improvements
 */
public class FabricEvents {

    public static void register() {
        // Player join/leave events
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            Vote2Sleep.getInstance().getEventManager().handlePlayerJoin(handler.player);
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            Vote2Sleep.getInstance().getEventManager().handlePlayerLeave(handler.player);
        });

        // Bed interaction event - enhanced for 1.20
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!world.isClient && player instanceof ServerPlayerEntity serverPlayer) {
                BlockPos pos = hitResult.getBlockPos();
                BlockState state = world.getBlockState(pos);

                // Check if player is interacting with a bed
                if (state.getBlock() instanceof BedBlock) {
                    if (Vote2Sleep.getInstance().getConfigManager().getAdvancedSettings().bedInteraction) {
                        // Try to start sleep vote instead of normal sleep
                        boolean voteStarted = Vote2Sleep.getInstance().getVoteManager().startSleepVote(serverPlayer, world);
                        if (voteStarted) {
                            // Cancel the bed interaction to prevent normal sleep
                            return ActionResult.SUCCESS;
                        }
                    }
                }
            }
            return ActionResult.PASS;
        });

        // Server player events
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            // Add delay to ensure player is fully loaded in 1.20
            Vote2Sleep.getInstance().getPlatformHelper().runTaskLater(() -> {
                Vote2Sleep.getInstance().getEventManager().handlePlayerJoin(newPlayer);
            }, 20); // 1 second delay
        });

        // World/dimension change event
        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
            // In 1.20.x, we need to be more careful about world changes
            if (oldPlayer.getWorld() != newPlayer.getWorld()) {
                Vote2Sleep.getInstance().getPlatformHelper().runTaskLater(() -> {
                    Vote2Sleep.getInstance().getEventManager().handlePlayerWorldChange(
                            newPlayer, oldPlayer.getWorld(), newPlayer.getWorld());
                }, 5); // Small delay to ensure world transition is complete
            }
        });
    }
}