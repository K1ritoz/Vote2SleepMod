package com.github.k1ritoz.vote2sleep.loader;

//? if fabric {
import com.github.k1ritoz.vote2sleep.core.Vote2SleepCore;
import com.github.k1ritoz.vote2sleep.mc.MinecraftPlayerAdapter;
import com.github.k1ritoz.vote2sleep.mc.MinecraftServerPlatform;
import com.github.k1ritoz.vote2sleep.mc.MinecraftWorldAdapter;
import com.github.k1ritoz.vote2sleep.mc.RuntimeSelfTest;
import com.github.k1ritoz.vote2sleep.mc.SleepBrigadierCommands;
import net.fabricmc.api.ModInitializer;
//? if >=1.19 {
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
//?} else {
/*import net.fabricmc.fabric.api.command.v1.CommandRegistrationCallback;*/
//?}
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
//? if >=26.1 {
/*import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;*/
//?} else {
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
//?}
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;

import java.nio.file.Path;
import java.util.logging.Logger;

public final class Vote2SleepFabric implements ModInitializer {
    private static final Logger LOGGER = Logger.getLogger("Vote2Sleep");
    private static MinecraftServerPlatform platform;
    private static Vote2SleepCore core;

    @Override
    public void onInitialize() {
        String modVersion = FabricLoader.getInstance().getModContainer(Vote2SleepCore.MOD_ID)
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse("2.0.0");
        String mcVersion = FabricLoader.getInstance().getModContainer("minecraft")
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
        Path configDir = FabricLoader.getInstance().getConfigDir().resolve(Vote2SleepCore.MOD_ID);

        //? if <=1.18.2 {
        /*CommandRegistrationCallback.EVENT.register(
                (dispatcher, dedicated) -> SleepBrigadierCommands.register(dispatcher, () -> core));*/
        //?} else {
        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> SleepBrigadierCommands.register(dispatcher, () -> core));
        //?}

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            platform = new MinecraftServerPlatform(server, "Fabric", modVersion, mcVersion, configDir, LOGGER);
            core = new Vote2SleepCore(platform);
            platform.attachCore(core);
            core.start();
            RuntimeSelfTest.scheduleIfEnabled(platform, core);
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (core != null) {
                core.stop();
                core = null;
            }
            if (platform != null) {
                platform.getTickScheduler().shutdown();
                platform = null;
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (platform != null) {
                platform.getTickScheduler().onServerTick();
            }
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (core != null) {
                core.getVoteService().handlePlayerJoin(new MinecraftPlayerAdapter(handler.player));
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            if (core != null) {
                core.getVoteService().handlePlayerQuit(new MinecraftPlayerAdapter(handler.player));
            }
        });

        //? if >=26.1 {
        /*ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) -> {*/
        //?} else {
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> {
        //?}
            if (core != null) {
                core.getVoteService().handleWorldChange(
                        new MinecraftPlayerAdapter(player, new MinecraftWorldAdapter(destination)),
                        new MinecraftWorldAdapter(origin),
                        new MinecraftWorldAdapter(destination)
                );
            }
        });

        //? if >=1.19 {
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            if (core != null && sender != null) {
                core.getAfkService().recordActivity(new MinecraftPlayerAdapter(sender));
            }
        });
        //?}

        EntitySleepEvents.ALLOW_SLEEPING.register((player, sleepingPos) -> {
            if (core != null && platform != null && player instanceof ServerPlayer sp) {
                platform.getScheduler().runLater(() -> {
                    if (core != null && !sp.hasDisconnected() && sp.isSleeping()) {
                        core.getVoteService().startSleepVoteFromBed(new MinecraftPlayerAdapter(sp));
                    }
                }, 1L);
            }
            return null;
        });

        EntitySleepEvents.STOP_SLEEPING.register((entity, sleepingPos) -> {
            if (core != null && entity instanceof ServerPlayer sp) {
                core.getVoteService().removeSleepVote(new MinecraftPlayerAdapter(sp));
            }
        });
    }
}
//?}
