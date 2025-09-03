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
import net.minecraft.particle.ParticleType;
import net.minecraft.particle.SimpleParticleType;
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
 * Platform helper implementation for Fabric MC 1.21.4-1.21.8
 * Updated with latest 1.21.x API changes and compatibility fixes
 */
public class FabricPlatformHelper implements PlatformHelper {

    private static final Logger LOGGER = LogManager.getLogger("Vote2Sleep");
    private final Map<UUID, FabricBossBar> bossBars = new ConcurrentHashMap<>();
    private final Map<String, ServerWorld> worldCache = new ConcurrentHashMap<>();
    private final ScheduledExecutorService taskScheduler = Executors.newScheduledThreadPool(4);
    private MinecraftServer server;

    public void setServer(MinecraftServer server) {
        this.server = server;
        if (server != null) {
            updateWorldCache();
        }
    }

    private void updateWorldCache() {
        worldCache.clear();
        if (server != null) {
            server.getWorlds().forEach(world -> {
                String worldName = world.getRegistryKey().getValue().toString();
                worldCache.put(worldName, world);
                LOGGER.debug("Cached world: {}", worldName);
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
            boolean created = configDir.mkdirs();
            if (created) {
                LOGGER.info("Created config directory: {}", configDir.getAbsolutePath());
            }
        }
        return configDir;
    }

    // World operations - updated for 1.21.4+ compatibility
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

            // Skip to dawn (1000 ticks into day)
            if (timeInDay >= 12542 && timeInDay <= 23459) { // Night time
                long timeToAdd = 24000 - timeInDay + 1000;
                serverWorld.setTimeOfDay(currentTime + timeToAdd);
            }
        }
    }

    @Override
    public void clearWeather(Object world) {
        if (world instanceof ServerWorld serverWorld) {
            // Set clear weather for 6000 ticks (5 minutes)
            serverWorld.setWeather(6000, 0, false, false);
        }
    }

    @Override
    public List<Object> getPlayersInWorld(Object world) {
        List<Object> players = new ArrayList<>();
        if (world instanceof ServerWorld serverWorld) {
            serverWorld.getPlayers().forEach(player -> players.add(player));
        }
        return players;
    }

    @Override
    public void spawnParticles(Object world, String particle, double x, double y, double z,
                               int count, double offsetX, double offsetY, double offsetZ, double speed) {
        if (world instanceof ServerWorld serverWorld) {
            try {
                Identifier particleId = Identifier.tryParse(particle);
                if (particleId != null && Registries.PARTICLE_TYPE.containsId(particleId)) {
                    ParticleType<?> particleType = Registries.PARTICLE_TYPE.get(particleId);
                    if (particleType instanceof SimpleParticleType simpleParticleType) {
                        serverWorld.spawnParticles(simpleParticleType, x, y, z, count, offsetX, offsetY, offsetZ, speed);
                    }
                }
            } catch (Exception e) {
                LOGGER.warn("Failed to spawn particles: " + particle, e);
            }
        }
    }

    // Player operations - updated for 1.21.4+ API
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
            server.getPlayerManager().getPlayerList().forEach(player -> players.add(player));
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
            try {
                OverlayMessageS2CPacket packet = new OverlayMessageS2CPacket(Text.literal(message));
                serverPlayer.networkHandler.sendPacket(packet);
            } catch (Exception e) {
                LOGGER.warn("Failed to send action bar message", e);
            }
        }
    }

    @Override
    public void sendTitle(Object player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            try {
                // Send timing packet first
                serverPlayer.networkHandler.sendPacket(new TitleFadeS2CPacket(fadeIn, stay, fadeOut));

                // Send subtitle first if provided
                if (subtitle != null && !subtitle.isEmpty()) {
                    SubtitleS2CPacket subtitlePacket = new SubtitleS2CPacket(Text.literal(subtitle));
                    serverPlayer.networkHandler.sendPacket(subtitlePacket);
                }

                // Send title if provided
                if (title != null && !title.isEmpty()) {
                    TitleS2CPacket titlePacket = new TitleS2CPacket(Text.literal(title));
                    serverPlayer.networkHandler.sendPacket(titlePacket);
                }
            } catch (Exception e) {
                LOGGER.warn("Failed to send title to player: " + getPlayerName(player), e);
            }
        }
    }

    @Override
    public void playSound(Object player, String sound, float volume, float pitch) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            try {
                Identifier soundId = Identifier.tryParse(sound);
                if (soundId != null && Registries.SOUND_EVENT.containsId(soundId)) {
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

            // Add regeneration effect
            serverPlayer.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.REGENERATION, 100, 1, false, false, true));

            // Add absorption hearts
            serverPlayer.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.ABSORPTION, 1200, 0, false, false, true));
        }
    }

    @Override
    public void feedPlayer(Object player) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            // Restore hunger and saturation
            serverPlayer.getHungerManager().add(20, 20.0f);

            // Add saturation effect
            serverPlayer.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.SATURATION, 400, 0, false, false, true));
        }
    }

    @Override
    public void resetPlayerSleepStatistics(Object player) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            try {
                serverPlayer.getStatHandler().setStat(serverPlayer,
                        Stats.CUSTOM.getOrCreateStat(Stats.TIME_SINCE_REST), 0);

                // Reset phantom spawn timer
                serverPlayer.getStatHandler().setStat(serverPlayer,
                        Stats.CUSTOM.getOrCreateStat(Stats.TIME_SINCE_DEATH), 0);
            } catch (Exception e) {
                LOGGER.warn("Failed to reset sleep statistics for player: " + getPlayerName(player), e);
            }
        }
    }

    // Permission operations - updated for 1.21.4+ with better mod integration
    @Override
    public Boolean hasPermission(Object player, String permission) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            // Try Fabric Permissions API first
            Boolean fabricResult = checkFabricPermissions(serverPlayer, permission);
            if (fabricResult != null) {
                return fabricResult;
            }

            // Try LuckPerms integration
            Boolean luckPermsResult = checkLuckPerms(serverPlayer, permission);
            if (luckPermsResult != null) {
                return luckPermsResult;
            }

            // For admin permissions, check OP status
            if (server != null && server.getPlayerManager().isOperator(serverPlayer.getGameProfile())) {
                if (permission.contains("admin") || permission.contains("reload") || permission.contains("force")) {
                    return true;
                }
            }
        }

        return null; // Use fallback system
    }

    private Boolean checkFabricPermissions(ServerPlayerEntity player, String permission) {
        try {
            // Check if Fabric Permissions API is available
            Class<?> permissionsClass = Class.forName("me.lucko.fabric.api.permissions.v0.Permissions");
            java.lang.reflect.Method checkMethod = permissionsClass.getMethod("check", ServerPlayerEntity.class, String.class);
            return (Boolean) checkMethod.invoke(null, player, permission);
        } catch (Exception e) {
            return null;
        }
    }

    private Boolean checkLuckPerms(ServerPlayerEntity player, String permission) {
        try {
            // Check if LuckPerms is available
            Class<?> providerClass = Class.forName("me.lucko.luckperms.api.LuckPermsProvider");
            Object api = providerClass.getMethod("get").invoke(null);

            Class<?> apiClass = Class.forName("me.lucko.luckperms.api.LuckPerms");
            Object userManager = apiClass.getMethod("getUserManager").invoke(api);

            Class<?> userManagerClass = Class.forName("me.lucko.luckperms.api.model.user.UserManager");
            Object user = userManagerClass.getMethod("getUser", UUID.class).invoke(userManager, player.getUuid());

            if (user != null) {
                Class<?> userClass = Class.forName("me.lucko.luckperms.api.model.user.User");
                Class<?> queryOptionsClass = Class.forName("me.lucko.luckperms.api.query.QueryOptions");
                Object queryOptions = queryOptionsClass.getMethod("nonContextual").invoke(null);

                Object cachedData = userClass.getMethod("getCachedData").invoke(user);
                Class<?> cachedUserDataClass = Class.forName("me.lucko.luckperms.api.cacheddata.CachedUserData");
                Object permissionData = cachedUserDataClass.getMethod("getPermissionData", queryOptionsClass).invoke(cachedData, queryOptions);

                Class<?> permissionDataClass = Class.forName("me.lucko.luckperms.api.cacheddata.CachedPermissionData");
                Class<?> tristateClass = Class.forName("me.lucko.luckperms.api.util.Tristate");
                Object result = permissionDataClass.getMethod("checkPermission", String.class).invoke(permissionData, permission);

                String tristateValue = result.toString();
                if ("TRUE".equals(tristateValue)) {
                    return true;
                } else if ("FALSE".equals(tristateValue)) {
                    return false;
                }
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }

    // Boss bar operations
    @Override
    public Object createBossBar(String title, String color, String style) {
        FabricBossBar bossBar = new FabricBossBar(title, color, style);
        bossBars.put(bossBar.getId(), bossBar);
        LOGGER.debug("Created boss bar: {} with color: {}, style: {}", title, color, style);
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

    @Override
    public Object getWorldByName(String worldName) {
        ServerWorld world = worldCache.get(worldName);
        if (world == null && server != null) {
            updateWorldCache();
            world = worldCache.get(worldName);
        }
        return world;
    }

    @Override
    public void runTaskLater(Runnable task, long delayTicks) {
        if (server != null && !server.isStopped()) {
            taskScheduler.schedule(() -> {
                if (server != null && !server.isStopped()) {
                    try {
                        server.execute(task);
                    } catch (Exception e) {
                        LOGGER.error("Error executing scheduled task", e);
                    }
                }
            }, delayTicks * 50, TimeUnit.MILLISECONDS); // 50ms per tick
        }
    }

    public void shutdown() {
        LOGGER.info("Shutting down FabricPlatformHelper...");

        // Clear boss bars
        int removedBossBars = 0;
        for (FabricBossBar bossBar : bossBars.values()) {
            try {
                bossBar.remove();
                removedBossBars++;
            } catch (Exception e) {
                LOGGER.warn("Error removing boss bar during shutdown", e);
            }
        }
        bossBars.clear();
        LOGGER.debug("Removed {} boss bars", removedBossBars);

        // Shutdown task scheduler
        taskScheduler.shutdown();
        try {
            if (!taskScheduler.awaitTermination(10, TimeUnit.SECONDS)) {
                LOGGER.warn("Task scheduler did not terminate within 10 seconds, forcing shutdown...");
                taskScheduler.shutdownNow();
                if (!taskScheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                    LOGGER.error("Task scheduler did not terminate cleanly");
                }
            }
        } catch (InterruptedException e) {
            LOGGER.warn("Shutdown interrupted, forcing task scheduler termination");
            taskScheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }

        // Clear world cache
        worldCache.clear();

        LOGGER.info("FabricPlatformHelper shutdown completed successfully");
    }
}