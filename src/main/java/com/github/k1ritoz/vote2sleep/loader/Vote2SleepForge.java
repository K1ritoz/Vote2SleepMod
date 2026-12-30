package com.github.k1ritoz.vote2sleep.loader;

//? if forge {
/*import com.github.k1ritoz.vote2sleep.core.Vote2SleepCore;
import com.github.k1ritoz.vote2sleep.mc.MinecraftPlayerAdapter;
import com.github.k1ritoz.vote2sleep.mc.MinecraftServerPlatform;
import com.github.k1ritoz.vote2sleep.mc.MinecraftWorldAdapter;
import com.github.k1ritoz.vote2sleep.mc.PermissionBridge;
import com.github.k1ritoz.vote2sleep.mc.RuntimeSelfTest;
import com.github.k1ritoz.vote2sleep.mc.SleepBrigadierCommands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
//? if >=1.18 {
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
//?} else {
/^import net.minecraftforge.fmlserverevents.FMLServerStartedEvent;
import net.minecraftforge.fmlserverevents.FMLServerStoppingEvent;^/
//?}
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
//? if <1.21.6 {
import net.minecraftforge.common.MinecraftForge;
//?}

import java.nio.file.Path;
import java.util.logging.Logger;

@Mod(Vote2SleepCore.MOD_ID)
public final class Vote2SleepForge {
    private static final Logger LOGGER = Logger.getLogger("Vote2Sleep");
    private static MinecraftServerPlatform platform;
    private static Vote2SleepCore core;

    public Vote2SleepForge() {
        String modVersion = ModList.get().getModContainerById(Vote2SleepCore.MOD_ID)
                .map(c -> c.getModInfo().getVersion().toString())
                .orElse("2.0.0");
        String mcVersion = ModList.get().getModContainerById("minecraft")
                .map(c -> c.getModInfo().getVersion().toString())
                .orElse("unknown");
        Path configDir = FMLPaths.CONFIGDIR.get().resolve(Vote2SleepCore.MOD_ID);

        //? if >=1.21.6 {
        /^net.minecraftforge.server.permission.events.PermissionGatherEvent.Nodes.BUS.addListener(PermissionBridge::registerNodes);
        RegisterCommandsEvent.BUS.addListener((RegisterCommandsEvent event) ->
                SleepBrigadierCommands.register(event.getDispatcher(), () -> core));

        ServerStartedEvent.BUS.addListener((ServerStartedEvent event) ->
                onServerStarted(event.getServer(), modVersion, mcVersion, configDir));
        ServerStoppingEvent.BUS.addListener((ServerStoppingEvent event) -> onServerStopping());
        TickEvent.ServerTickEvent.Post.BUS.addListener((TickEvent.ServerTickEvent.Post event) -> {
            if (platform != null) platform.getTickScheduler().onServerTick();
        });
        PlayerEvent.PlayerLoggedInEvent.BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (core != null && event.getEntity() instanceof ServerPlayer sp) {
                core.getVoteService().handlePlayerJoin(new MinecraftPlayerAdapter(sp));
            }
        });
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (core != null && event.getEntity() instanceof ServerPlayer sp) {
                core.getVoteService().handlePlayerQuit(new MinecraftPlayerAdapter(sp));
            }
        });
        PlayerEvent.PlayerChangedDimensionEvent.BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent event) ->
                onDimensionChange(event));
        ServerChatEvent.BUS.addListener((ServerChatEvent event) -> {
            if (core != null && event.getPlayer() != null) {
                core.getAfkService().recordActivity(new MinecraftPlayerAdapter(event.getPlayer()));
            }
        });
        PlayerSleepInBedEvent.BUS.addListener((PlayerSleepInBedEvent event) -> {
            if (core != null && platform != null && event.getEntity() instanceof ServerPlayer sp) {
                platform.getScheduler().runLater(() -> {
                    if (core != null && !sp.hasDisconnected() && sp.isSleeping()) {
                        core.getVoteService().startSleepVoteFromBed(new MinecraftPlayerAdapter(sp));
                    }
                }, 1L);
            }
        });
        PlayerWakeUpEvent.BUS.addListener((PlayerWakeUpEvent event) -> {
            if (core != null && event.getEntity() instanceof ServerPlayer sp && event.wakeImmediately()) {
                core.getVoteService().removeSleepVote(new MinecraftPlayerAdapter(sp));
            }
        });^/
        //?} else {
        //? if >=1.18.2 {
        MinecraftForge.EVENT_BUS.addListener(PermissionBridge::registerNodes);
        //?}
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
                SleepBrigadierCommands.register(event.getDispatcher(), () -> core));
        //? if >=1.18 {
        MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent event) ->
                onServerStarted(event.getServer(), modVersion, mcVersion, configDir));
        MinecraftForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> onServerStopping());
        //?} else {
        /^MinecraftForge.EVENT_BUS.addListener((FMLServerStartedEvent event) ->
                onServerStarted(event.getServer(), modVersion, mcVersion, configDir));
        MinecraftForge.EVENT_BUS.addListener((FMLServerStoppingEvent event) -> onServerStopping());^/
        //?}
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END && platform != null) {
                platform.getTickScheduler().onServerTick();
            }
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            //? if >=1.19 {
            Object ent = event.getEntity();
            //?} else {
            /^Object ent = event.getPlayer();^/
            //?}
            if (core != null && ent instanceof ServerPlayer sp) {
                core.getVoteService().handlePlayerJoin(new MinecraftPlayerAdapter(sp));
            }
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            //? if >=1.19 {
            Object ent = event.getEntity();
            //?} else {
            /^Object ent = event.getPlayer();^/
            //?}
            if (core != null && ent instanceof ServerPlayer sp) {
                core.getVoteService().handlePlayerQuit(new MinecraftPlayerAdapter(sp));
            }
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent event) ->
                onDimensionChange(event));
        MinecraftForge.EVENT_BUS.addListener((ServerChatEvent event) -> {
            if (core != null && event.getPlayer() != null) {
                core.getAfkService().recordActivity(new MinecraftPlayerAdapter(event.getPlayer()));
            }
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerSleepInBedEvent event) -> {
            //? if >=1.19 {
            Object ent = event.getEntity();
            //?} else {
            /^Object ent = event.getPlayer();^/
            //?}
            if (core != null && platform != null && ent instanceof ServerPlayer sp) {
                platform.getScheduler().runLater(() -> {
                    if (core != null && !sp.hasDisconnected() && sp.isSleeping()) {
                        core.getVoteService().startSleepVoteFromBed(new MinecraftPlayerAdapter(sp));
                    }
                }, 1L);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerWakeUpEvent event) -> {
            //? if >=1.19 {
            Object ent = event.getEntity();
            //?} else {
            /^Object ent = event.getPlayer();^/
            //?}
            if (core != null && ent instanceof ServerPlayer sp && event.wakeImmediately()) {
                core.getVoteService().removeSleepVote(new MinecraftPlayerAdapter(sp));
            }
        });
        //?}
    }

    private static void onServerStarted(net.minecraft.server.MinecraftServer server, String modVersion, String mcVersion, Path configDir) {
        platform = new MinecraftServerPlatform(server, "Forge", modVersion, mcVersion, configDir, LOGGER);
        core = new Vote2SleepCore(platform);
        platform.attachCore(core);
        core.start();
        RuntimeSelfTest.scheduleIfEnabled(platform, core);
    }

    private static void onServerStopping() {
        if (core != null) {
            core.stop();
            core = null;
        }
        if (platform != null) {
            platform.getTickScheduler().shutdown();
            platform = null;
        }
    }

    private static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        //? if >=1.19 {
        Object ent = event.getEntity();
        //?} else {
        /^Object ent = event.getPlayer();^/
        //?}
        if (core != null && platform != null && ent instanceof ServerPlayer sp) {
            ServerLevel from = platform.getServer().getLevel(event.getFrom());
            ServerLevel to = platform.getServer().getLevel(event.getTo());
            if (from != null && to != null) {
                core.getVoteService().handleWorldChange(
                        new MinecraftPlayerAdapter(sp, new MinecraftWorldAdapter(to)),
                        new MinecraftWorldAdapter(from),
                        new MinecraftWorldAdapter(to)
                );
            }
        }
    }
}
*/
//?}
