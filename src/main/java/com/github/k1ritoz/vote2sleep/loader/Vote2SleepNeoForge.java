package com.github.k1ritoz.vote2sleep.loader;

//? if neoforge {
/*import com.github.k1ritoz.vote2sleep.core.Vote2SleepCore;
import com.github.k1ritoz.vote2sleep.mc.MinecraftPlayerAdapter;
import com.github.k1ritoz.vote2sleep.mc.MinecraftServerPlatform;
import com.github.k1ritoz.vote2sleep.mc.MinecraftWorldAdapter;
import com.github.k1ritoz.vote2sleep.mc.PermissionBridge;
import com.github.k1ritoz.vote2sleep.mc.RuntimeSelfTest;
import com.github.k1ritoz.vote2sleep.mc.SleepBrigadierCommands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
//? if >=1.20.6 {
import net.neoforged.neoforge.event.tick.ServerTickEvent;
//?} else {
/^import net.neoforged.neoforge.event.TickEvent;^/
//?}
//? if >=1.20.6 {
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
//?} else {
/^import net.neoforged.neoforge.event.entity.player.PlayerSleepInBedEvent;^/
//?}

import java.nio.file.Path;
import java.util.logging.Logger;

@Mod(Vote2SleepCore.MOD_ID)
public final class Vote2SleepNeoForge {
    private static final Logger LOGGER = Logger.getLogger("Vote2Sleep");
    private static MinecraftServerPlatform platform;
    private static Vote2SleepCore core;

    public Vote2SleepNeoForge() {
        String modVersion = ModList.get().getModContainerById(Vote2SleepCore.MOD_ID)
                .map(c -> c.getModInfo().getVersion().toString())
                .orElse("2.0.0");
        String mcVersion = ModList.get().getModContainerById("minecraft")
                .map(c -> c.getModInfo().getVersion().toString())
                .orElse("unknown");
        Path configDir = FMLPaths.CONFIGDIR.get().resolve(Vote2SleepCore.MOD_ID);

        NeoForge.EVENT_BUS.addListener(PermissionBridge::registerNodes);

        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
                SleepBrigadierCommands.register(event.getDispatcher(), () -> core));

        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> {
            platform = new MinecraftServerPlatform(event.getServer(), "NeoForge", modVersion, mcVersion, configDir, LOGGER);
            core = new Vote2SleepCore(platform);
            platform.attachCore(core);
            core.start();
            RuntimeSelfTest.scheduleIfEnabled(platform, core);
        });

        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> {
            if (core != null) {
                core.stop();
                core = null;
            }
            if (platform != null) {
                platform.getTickScheduler().shutdown();
                platform = null;
            }
        });

        //? if >=1.20.6 {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            if (platform != null) {
                platform.getTickScheduler().onServerTick();
            }
        });
        //?} else {
        /^NeoForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END && platform != null) {
                platform.getTickScheduler().onServerTick();
            }
        });^/
        //?}

        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (core != null && event.getEntity() instanceof ServerPlayer sp) {
                core.getVoteService().handlePlayerJoin(new MinecraftPlayerAdapter(sp));
            }
        });

        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (core != null && event.getEntity() instanceof ServerPlayer sp) {
                core.getVoteService().handlePlayerQuit(new MinecraftPlayerAdapter(sp));
            }
        });

        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> {
            if (core != null && platform != null && event.getEntity() instanceof ServerPlayer sp) {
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
        });

        NeoForge.EVENT_BUS.addListener((ServerChatEvent event) -> {
            if (core != null && event.getPlayer() != null) {
                core.getAfkService().recordActivity(new MinecraftPlayerAdapter(event.getPlayer()));
            }
        });

        //? if >=1.20.6 {
        NeoForge.EVENT_BUS.addListener((CanPlayerSleepEvent event) -> {
            if (core != null && platform != null && event.getEntity() instanceof ServerPlayer sp) {
                platform.getScheduler().runLater(() -> {
                    if (core != null && !sp.hasDisconnected() && sp.isSleeping()) {
                        core.getVoteService().startSleepVoteFromBed(new MinecraftPlayerAdapter(sp));
                    }
                }, 1L);
            }
        });
        //?} else {
        /^NeoForge.EVENT_BUS.addListener((PlayerSleepInBedEvent event) -> {
            if (core != null && platform != null && event.getEntity() instanceof ServerPlayer sp) {
                platform.getScheduler().runLater(() -> {
                    if (core != null && !sp.hasDisconnected() && sp.isSleeping()) {
                        core.getVoteService().startSleepVoteFromBed(new MinecraftPlayerAdapter(sp));
                    }
                }, 1L);
            }
        });^/
        //?}

        NeoForge.EVENT_BUS.addListener((PlayerWakeUpEvent event) -> {
            if (core != null && event.getEntity() instanceof ServerPlayer sp && event.wakeImmediately()) {
                core.getVoteService().removeSleepVote(new MinecraftPlayerAdapter(sp));
            }
        });
    }
}
*/
//?}
