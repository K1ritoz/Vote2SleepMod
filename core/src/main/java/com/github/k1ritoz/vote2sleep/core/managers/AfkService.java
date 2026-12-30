package com.github.k1ritoz.vote2sleep.core.managers;

import com.github.k1ritoz.vote2sleep.core.config.ConfigManager;
import com.github.k1ritoz.vote2sleep.core.spi.ModHooks;
import com.github.k1ritoz.vote2sleep.core.spi.ModPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AfkService {
    private final ConfigManager config;
    private final ModHooks hooks;
    private final Map<UUID, Long> lastActivityByPlayer = new ConcurrentHashMap<>();
    private final Map<UUID, PoseSnapshot> lastPoseByPlayer = new ConcurrentHashMap<>();

    public AfkService(ConfigManager config, ModHooks hooks) {
        this.config = config;
        this.hooks = hooks;
    }

    public void recordActivity(ModPlayer player) {
        if (player == null || isNpc(player)) {
            return;
        }
        lastActivityByPlayer.put(player.getUuid(), System.currentTimeMillis());
        lastPoseByPlayer.put(player.getUuid(), PoseSnapshot.from(player));
    }

    public void pollMovement(Iterable<ModPlayer> players) {
        if (!config.isAfkDetectionEnabled() || !config.isInternalAfkDetectionEnabled()) {
            return;
        }
        boolean trackLook = config.shouldTrackAfkLookMovement();
        long now = System.currentTimeMillis();
        for (ModPlayer player : players) {
            if (player == null || isNpc(player)) {
                continue;
            }
            UUID uuid = player.getUuid();
            PoseSnapshot current = PoseSnapshot.from(player);
            PoseSnapshot previous = lastPoseByPlayer.put(uuid, current);
            if (previous == null) {
                lastActivityByPlayer.putIfAbsent(uuid, now);
                continue;
            }
            if (current.hasMovedFrom(previous, trackLook)) {
                lastActivityByPlayer.put(uuid, now);
            }
        }
    }

    public void forgetPlayer(UUID uuid) {
        if (uuid != null) {
            lastActivityByPlayer.remove(uuid);
            lastPoseByPlayer.remove(uuid);
        }
    }

    public void clear() {
        lastActivityByPlayer.clear();
        lastPoseByPlayer.clear();
    }

    public boolean isPlayerAfk(ModPlayer player) {
        if (player == null || isNpc(player) || !config.isAfkDetectionEnabled()) {
            return false;
        }

        if (config.areAfkHooksEnabled() && hooks != null) {
            Optional<Boolean> external = hooks.getExternalAfkStatus(player);
            if (external.isPresent()) {
                return external.get();
            }
        }

        if (config.isInternalAfkDetectionEnabled()) {
            long now = System.currentTimeMillis();
            long last = lastActivityByPlayer.computeIfAbsent(player.getUuid(), ignored -> now);
            long timeoutMs = config.getInternalAfkTimeoutSeconds() * 1000L;
            return timeoutMs > 0 && now - last >= timeoutMs;
        }

        return false;
    }

    public long getInactiveSeconds(ModPlayer player) {
        if (player == null) {
            return 0L;
        }
        Long last = lastActivityByPlayer.get(player.getUuid());
        if (last == null) {
            return 0L;
        }
        return Math.max(0L, (System.currentTimeMillis() - last) / 1000L);
    }

    public int getAfkPlayerCount(Iterable<ModPlayer> players) {
        int count = 0;
        for (ModPlayer p : players) {
            if (!isNpc(p) && !isVanished(p) && isPlayerAfk(p)) {
                count++;
            }
        }
        return count;
    }

    public List<String> getDiagnostics(ModPlayer player) {
        List<String> lines = new ArrayList<>();
        lines.add("&7NPC/FakePlayer: " + (isNpc(player) ? "&eYES" : "&aNO") +
                " &8| &7Vanished: " + (isVanished(player) ? "&eYES" : "&aNO") +
                " &8| &7Final AFK: " + (isPlayerAfk(player) ? "&cYES" : "&aNO"));

        if (!config.isAfkDetectionEnabled()) {
            lines.add("&7AFK Detection: &cDISABLED");
            return lines;
        }

        boolean externalAnswered = false;
        if (hooks != null) {
            for (String hookLine : hooks.getDiagnostics(player)) {
                lines.add(hookLine);
            }
            Optional<Boolean> external = config.areAfkHooksEnabled() ? hooks.getExternalAfkStatus(player) : Optional.empty();
            externalAnswered = external.isPresent();
        }

        if (config.isInternalAfkDetectionEnabled()) {
            long inactive = getInactiveSeconds(player);
            int timeout = config.getInternalAfkTimeoutSeconds();
            boolean internalAfk = timeout > 0 && inactive >= timeout;
            String mode = externalAnswered ? "&8(skipped, external hook answered)" : (internalAfk ? "&cAFK" : "&aACTIVE");
            lines.add("&7  Internal fallback: &e" + inactive + "s&7/&e" + timeout + "s " + mode);
        }

        return lines;
    }

    private boolean isNpc(ModPlayer player) {
        return config.shouldIgnoreNpcs() && hooks != null && hooks.isNpcOrFakePlayer(player);
    }

    private boolean isVanished(ModPlayer player) {
        return config.shouldIgnoreVanished() && hooks != null && hooks.isVanished(player);
    }

    private record PoseSnapshot(String worldKey, double x, double y, double z, float yaw, float pitch) {
        static PoseSnapshot from(ModPlayer p) {
            return new PoseSnapshot(
                    p.getWorld() != null ? p.getWorld().getKey() : "",
                    p.getX(), p.getY(), p.getZ(), p.getYaw(), p.getPitch()
            );
        }

        boolean hasMovedFrom(PoseSnapshot other, boolean trackLook) {
            if (!worldKey.equals(other.worldKey)) {
                return true;
            }
            double dx = x - other.x;
            double dy = y - other.y;
            double dz = z - other.z;
            if ((dx * dx + dy * dy + dz * dz) > 0.01) {
                return true;
            }
            if (trackLook) {
                return Math.abs(yaw - other.yaw) > 1.5f || Math.abs(pitch - other.pitch) > 1.5f;
            }
            return false;
        }
    }
}
