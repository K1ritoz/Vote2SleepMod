package com.github.k1ritoz.vote2sleep.fabric.utils;

import com.github.k1ritoz.vote2sleep.utils.PlatformHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.OverlayMessageS2CPacket;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.DefaultParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.GameRules;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Platform helper implementation for Fabric MC 1.20
 * Updated with 1.20 specific API changes and improvements
 */
public class FabricPlatformHelper implements PlatformHelper {

    private static final Logger LOGGER = LogManager.getLogger("Vote2Sleep");
    private final Map<UUID, FabricBossBar> bossBars = new ConcurrentHashMap<>();
    private final Map<String, ServerWorld> worldCache = new ConcurrentHashMap<>();
    private final ScheduledExecutorService taskScheduler = Executors.newScheduledThreadPool(2);
    private MinecraftServer server;

    public void setServer(MinecraftServer server) {
        this.server = server;
        // Update world cache with 1.20 world registration
        if (server != null) {
            server.getWorlds().forEach(world -> {
                String worldName = world.getRegistryKey().getValue().toString();
                worldCache.put(worldName, world);
            });
        }
    }

    @Override
    public Logger getLogger() {
        return LOGGER;
    }

    @Override
    public File getConfigDirectory() {
        File configDir = FabricLoader.getInstance().getConfigDir().resolve("vote2sleep").toFile();
        if (!configDir.exists()) {
            configDir.mkdirs();
        }
        return configDir;
    }

    // World operations
    @Override
    public String getWorldName(Object world) {
        if (world instanceof ServerWorld serverWorld) {
            return serverWorld.getRegistryKey().getValue().toString();
        }
        return "unknown";
    }

    @Override
    public long getWorldTime(Object world) {
        if (world instanceof ServerWorld serverWorld) {
            return serverWorld.getTimeOfDay();
        }
        return 0;
    }

    @Override
    public boolean isWorldStormy(Object world) {
        if (world instanceof ServerWorld serverWorld) {
            return serverWorld.isThundering() || serverWorld.isRaining();
        }
        return false;
    }

    @Override
    public void skipNight(Object world) {
        if (world instanceof ServerWorld serverWorld) {
            long currentTime = serverWorld.getTimeOfDay();
            long timeInDay = currentTime % 24000;

            if (timeInDay >= 12542 && timeInDay <= 23459) { // Night time
                long timeToAdd = 24000 - timeInDay;
                serverWorld.setTimeOfDay(currentTime + timeToAdd);
            }
        }
    }

    @Override
    public void clearWeather(Object world) {
        if (world instanceof ServerWorld serverWorld) {
            // Enhanced weather clearing for 1.20
            serverWorld.setWeather(6000, 0, false, false);

            // Ensure weather is properly synchronized
            if (serverWorld.getGameRules().getBoolean(GameRules.DO_WEATHER_CYCLE)) {
                serverWorld.resetWeather();
            }
        }
    }

    @Override
    public List<Object> getPlayersInWorld(Object world) {
        List<Object> players = new ArrayList<>();
        if (world instanceof ServerWorld serverWorld) {
            for (ServerPlayerEntity player : serverWorld.getPlayers()) {
                players.add(player);
            }
        }
        return players;
    }

    @Override
    public void spawnParticles(Object world, String particle, double x, double y, double z,
                               int count, double offsetX, double offsetY, double offsetZ, double speed) {
        if (world instanceof ServerWorld serverWorld) {
            try {
                Identifier particleId = Identifier.tryParse(particle);
                if (particleId != null) {
                    DefaultParticleType particleType = (DefaultParticleType) Registries.PARTICLE_TYPE.get(particleId);
                    if (particleType != null) {
                        serverWorld.spawnParticles(particleType, x, y, z, count, offsetX, offsetY, offsetZ, speed);
                    }
                }
            } catch (Exception e) {
                LOGGER.warn("Failed to spawn particles: " + particle, e);
            }
        }
    }

    // Player operations
    @Override
    public String getPlayerName(Object player) {
        if (player instanceof PlayerEntity playerEntity) {
            return playerEntity.getName().getString();
        }
        return "unknown";
    }

    @Override
    public UUID getPlayerUUID(Object player) {
        if (player instanceof PlayerEntity playerEntity) {
            return playerEntity.getUuid();
        }
        return null;
    }

    @Override
    public double[] getPlayerPosition(Object player) {
        if (player instanceof PlayerEntity playerEntity) {
            return new double[]{playerEntity.getX(), playerEntity.getY(), playerEntity.getZ()};
        }
        return new double[]{0, 0, 0};
    }

    @Override
    public float getPlayerYaw(Object player) {
        if (player instanceof PlayerEntity playerEntity) {
            return playerEntity.getYaw(1.0f);
        }
        return 0;
    }

    @Override
    public Object getPlayerWorld(Object player) {
        if (player instanceof PlayerEntity playerEntity) {
            return playerEntity.getWorld();
        }
        return null;
    }

    @Override
    public String getPlayerGameMode(Object player) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            return serverPlayer.interactionManager.getGameMode().getName().toUpperCase();
        }
        return "SURVIVAL";
    }

    @Override
    public boolean isPlayerOp(Object player) {
        if (player instanceof ServerPlayerEntity serverPlayer && server != null) {
            return server.getPlayerManager().isOperator(serverPlayer.getGameProfile());
        }
        return false;
    }

    @Override
    public Object getPlayerByUUID(UUID uuid) {
        if (server != null) {
            return server.getPlayerManager().getPlayer(uuid);
        }
        return null;
    }

    @Override
    public List<Object> getAllOnlinePlayers() {
        List<Object> players = new ArrayList<>();
        if (server != null) {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                players.add(player);
            }
        }
        return players;
    }

    @Override
    public void sendMessage(Object player, String message) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            serverPlayer.sendMessage(Text.literal(message), false);
        }
    }

    @Override
    public void sendActionBar(Object player, String message) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            // Enhanced action bar for 1.20 using proper packet
            OverlayMessageS2CPacket packet = new OverlayMessageS2CPacket(Text.literal(message));
            serverPlayer.networkHandler.sendPacket(packet);
        }
    }

    @Override
    public void playSound(Object player, String sound, float volume, float pitch) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            try {
                Identifier soundId = Identifier.tryParse(sound);
                if (soundId != null) {
                    SoundEvent soundEvent = Registries.SOUND_EVENT.get(soundId);
                    if (soundEvent != null) {
                        ServerWorld world = (ServerWorld) serverPlayer.getWorld();
                        world.playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                                soundEvent, SoundCategory.MASTER, volume, pitch);
                    }
                }
            } catch (Exception e) {
                LOGGER.warn("Failed to play sound: " + sound, e);
            }
        }
    }

    @Override
    public void healPlayer(Object player) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            serverPlayer.setHealth(serverPlayer.getMaxHealth());

            // Add regeneration effect for smoother healing in 1.20.x
            serverPlayer.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.REGENERATION, 60, 2, false, false, true));
        }
    }

    @Override
    public void feedPlayer(Object player) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            serverPlayer.getHungerManager().add(20, 20.0f);

            // Add saturation effect for 1.20.x
            serverPlayer.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.SATURATION, 200, 0, false, false, true));
        }
    }

    @Override
    public void resetPlayerSleepStatistics(Object player) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            try {
                serverPlayer.getStatHandler().setStat(serverPlayer,
                        Stats.CUSTOM.getOrCreateStat(Stats.TIME_SINCE_REST), 0);
            } catch (Exception e) {
                LOGGER.warn("Failed to reset sleep statistics for player: " + getPlayerName(player), e);
            }
        }
    }

    // Enhanced title support for 1.20 with improved packet system
    @Override
    public void sendTitle(Object player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            try {
                // Send timing packet first
                serverPlayer.networkHandler.sendPacket(new TitleFadeS2CPacket(fadeIn, stay, fadeOut));

                // Send title if provided
                if (title != null && !title.isEmpty()) {
                    TitleS2CPacket titlePacket = new TitleS2CPacket(Text.literal(title));
                    serverPlayer.networkHandler.sendPacket(titlePacket);
                }

                // Send subtitle if provided
                if (subtitle != null && !subtitle.isEmpty()) {
                    SubtitleS2CPacket subtitlePacket = new SubtitleS2CPacket(Text.literal(subtitle));
                    serverPlayer.networkHandler.sendPacket(subtitlePacket);
                }

            } catch (Exception e) {
                LOGGER.warn("Failed to send title to player: " + getPlayerName(player), e);
            }
        }
    }

    /**
     * Platform-level permission check.
     * Returns:
     *  - true: permission explicitly granted
     *  - false: permission explicitly denied
     *  - null: unknown/fallback to PermissionManager
     *
     * OP status does NOT automatically grant exempt privileges!
     */
    @Override
    public Boolean hasPermission(Object player, String permission) {
        if (!(player instanceof ServerPlayerEntity serverPlayer)) return null;

        try {
            // Check Fabric Permissions API (if present)
            Class.forName("me.lucko.fabric.api.permissions.v0.Permissions");
            return null; // fallback to PermissionManager
        } catch (ClassNotFoundException ignored) {}

        try {
            // Check LuckPerms API (if present)
            Class.forName("me.lucko.luckperms.api.LuckPermsProvider");
            return null; // fallback to PermissionManager
        } catch (ClassNotFoundException ignored) {}

        // Never grant exempt based on OP
        if ("vote2sleep.exempt".equals(permission)) {
            return false;
        }

        // For other admin commands, OP can grant permission (optional)
        if (server != null && server.getPlayerManager().isOperator(serverPlayer.getGameProfile())) {
            if (permission.startsWith("vote2sleep.admin") || permission.startsWith("vote2sleep.reload") || permission.startsWith("vote2sleep.force")) {
                return true;
            }
        }

        // Unknown permissions -> fallback
        return null;
    }

    // Boss bar operations
    @Override
    public Object createBossBar(String title, String color, String style) {
        FabricBossBar bossBar = new FabricBossBar(title, color, style);
        bossBars.put(bossBar.getId(), bossBar);
        return bossBar;
    }

    @Override
    public void updateBossBar(Object bossBar, String title, double progress) {
        if (bossBar instanceof FabricBossBar fabricBossBar) {
            fabricBossBar.setTitle(title);
            fabricBossBar.setProgress(progress);
        }
    }

    @Override
    public void addPlayerToBossBar(Object bossBar, Object player) {
        if (bossBar instanceof FabricBossBar fabricBossBar && player instanceof ServerPlayerEntity serverPlayer) {
            fabricBossBar.addPlayer(serverPlayer);
        }
    }

    @Override
    public void removePlayerFromBossBar(Object bossBar, Object player) {
        if (bossBar instanceof FabricBossBar fabricBossBar && player instanceof ServerPlayerEntity serverPlayer) {
            fabricBossBar.removePlayer(serverPlayer);
        }
    }

    @Override
    public void showBossBar(Object bossBar) {
        if (bossBar instanceof FabricBossBar fabricBossBar) {
            fabricBossBar.setVisible(true);
        }
    }

    @Override
    public void hideBossBar(Object bossBar) {
        if (bossBar instanceof FabricBossBar fabricBossBar) {
            fabricBossBar.setVisible(false);
        }
    }

    @Override
    public void removeBossBar(Object bossBar) {
        if (bossBar instanceof FabricBossBar fabricBossBar) {
            bossBars.remove(fabricBossBar.getId());
            fabricBossBar.remove();
        }
    }

    // World lookup
    @Override
    public Object getWorldByName(String worldName) {
        ServerWorld world = worldCache.get(worldName);
        if (world == null && server != null) {
            // Try to find world by name in server worlds
            for (ServerWorld serverWorld : server.getWorlds()) {
                String name = serverWorld.getRegistryKey().getValue().toString();
                if (name.equals(worldName)) {
                    worldCache.put(worldName, serverWorld);
                    return serverWorld;
                }
            }
        }
        return world;
    }

    // Task scheduling
    @Override
    public void runTaskLater(Runnable task, long delayTicks) {
        if (server != null) {
            taskScheduler.schedule(() -> {
                if (server != null && !server.isStopped()) {
                    server.execute(task);
                }
            }, delayTicks * 50, TimeUnit.MILLISECONDS); // 50ms per tick
        }
    }

    // Cleanup method
    public void shutdown() {
        // Clear and remove all boss bars
        for (FabricBossBar bossBar : bossBars.values()) {
            try {
                bossBar.remove();
            } catch (Exception e) {
                LOGGER.warn("Error removing boss bar during shutdown", e);
            }
        }
        bossBars.clear();

        // Shutdown task scheduler
        taskScheduler.shutdown();
        try {
            if (!taskScheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                taskScheduler.shutdownNow();
                if (!taskScheduler.awaitTermination(2, TimeUnit.SECONDS)) {
                    LOGGER.warn("Task scheduler did not terminate cleanly");
                }
            }
        } catch (InterruptedException e) {
            taskScheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }

        // Clear world cache
        worldCache.clear();

        LOGGER.info("FabricPlatformHelper shutdown completed");
    }
}