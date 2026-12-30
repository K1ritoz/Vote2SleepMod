package com.github.k1ritoz.vote2sleep.core.managers;

import com.github.k1ritoz.vote2sleep.core.config.ConfigManager;
import com.github.k1ritoz.vote2sleep.core.i18n.MessageManager;
import com.github.k1ritoz.vote2sleep.core.spi.BossBarColor;
import com.github.k1ritoz.vote2sleep.core.spi.BossBarStyle;
import com.github.k1ritoz.vote2sleep.core.spi.CancellableTask;
import com.github.k1ritoz.vote2sleep.core.spi.ModBossBar;
import com.github.k1ritoz.vote2sleep.core.spi.ModHooks;
import com.github.k1ritoz.vote2sleep.core.spi.ModPlayer;
import com.github.k1ritoz.vote2sleep.core.spi.ModTaskScheduler;
import com.github.k1ritoz.vote2sleep.core.spi.ModWorld;
import com.github.k1ritoz.vote2sleep.core.utils.DawnAnimationMath;
import com.github.k1ritoz.vote2sleep.core.utils.DawnAnimationMath.EasingMode;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

public final class DawnAnimationService {
    private static final int PARTICLE_INTERVAL_TICKS = 4;

    private final ConfigManager config;
    private final MessageManager messages;
    private final ModTaskScheduler scheduler;
    private final ModHooks hooks;
    private final Logger logger;

    private final Map<UUID, CancellableTask> activeAnimations = new ConcurrentHashMap<>();
    private final Map<UUID, ModBossBar> animationBossBars = new ConcurrentHashMap<>();
    private final Object lock = new Object();

    public DawnAnimationService(ConfigManager config, MessageManager messages,
                                ModTaskScheduler scheduler, ModHooks hooks, Logger logger) {
        this.config = config;
        this.messages = messages;
        this.scheduler = scheduler;
        this.hooks = hooks;
        this.logger = logger;
    }

    public void startDawnAnimation(ModWorld world, Runnable onComplete) {
        if (!config.isDawnAnimationEnabled()) {
            if (onComplete != null) onComplete.run();
            return;
        }

        synchronized (lock) {
            if (activeAnimations.containsKey(world.getId())) {
                return;
            }
            if (!SleepVoteService.isNight(world)) {
                if (onComplete != null) onComplete.run();
                return;
            }

            int durationSeconds = Math.max(1, Math.min(config.getDawnAnimationDuration(), 30));
            int totalTicks = durationSeconds * 20;
            long targetTimeOfDay = config.getDawnTargetTime();
            EasingMode easingMode = EasingMode.fromConfig(config.getDawnEasing());

            long startFullTime = world.getFullTime();
            long endFullTime = DawnAnimationMath.computeNextMorningFullTime(startFullTime, targetTimeOfDay);
            long totalDistance = endFullTime - startFullTime;

            if (config.isDebugMode()) {
                logger.info("Dawn animation: fullTime " + startFullTime + " -> " + endFullTime +
                        " (+" + totalDistance + " ticks) over " + totalTicks + " ticks (" + easingMode + ")");
            }

            createVisuals(world);

            AtomicInteger currentTick = new AtomicInteger(0);
            CancellableTask task = scheduler.runTimer(() -> {
                if (!activeAnimations.containsKey(world.getId())) {
                    return;
                }
                int tick = currentTick.incrementAndGet();
                if (tick >= totalTicks) {
                    finalizeAnimation(world, endFullTime, onComplete);
                    return;
                }
                double progress = (double) tick / totalTicks;
                long newTime = DawnAnimationMath.interpolateFullTime(startFullTime, totalDistance, progress, easingMode);
                world.setFullTime(newTime);
                updateVisuals(world, progress, tick);
            }, 1L, 1L);

            activeAnimations.put(world.getId(), task);
        }
    }

    private void createVisuals(ModWorld world) {
        if (config.isDawnBossBarEnabled()) {
            BossBarColor color = BossBarColor.fromConfig(config.getDawnBossBarColor(), BossBarColor.YELLOW);
            BossBarStyle style = BossBarStyle.fromConfig(config.getDawnBossBarStyle(), BossBarStyle.SOLID);
            ModBossBar bar = world.createBossBar(messages.format("dawn-animation-title"), color, style);
            for (ModPlayer p : world.getPlayers()) {
                if (!isNpc(p)) {
                    bar.addPlayer(p);
                }
            }
            bar.setProgress(0.0);
            bar.setVisible(true);
            animationBossBars.put(world.getId(), bar);
        }

        if (config.isDawnTitleEnabled() && config.areTitlesEnabled()) {
            for (ModPlayer p : world.getPlayers()) {
                if (!isNpc(p)) {
                    messages.sendTitle(p, "dawn-animation-start-title", "dawn-animation-start-subtitle", 10, 40, 10);
                }
            }
        }

        if (config.areSoundsEnabled()) {
            String sound = config.getDawnSound();
            for (ModPlayer p : world.getPlayers()) {
                if (!isNpc(p)) {
                    p.playSound(sound, 0.6f, 1.1f);
                }
            }
        }
    }

    private void updateVisuals(ModWorld world, double progress, int tick) {
        ModBossBar bar = animationBossBars.get(world.getId());
        if (bar != null) {
            double clamped = Math.max(0.0, Math.min(1.0, progress));
            bar.setProgress(clamped);
            bar.setTitle(messages.format("dawn-animation-progress",
                    Map.of("progress", String.valueOf((int) Math.round(clamped * 100.0)))));
        }

        if (config.isDawnParticlesEnabled() && tick % PARTICLE_INTERVAL_TICKS == 0) {
            String particle = config.getDawnParticleType();
            for (ModPlayer p : world.getPlayers()) {
                if (!isNpc(p) && Math.random() < 0.6) {
                    world.spawnParticle(particle, p.getX(), p.getY() + 2.0, p.getZ(), 3, 1.5, 0.8, 1.5, 0.05);
                }
            }
        }
    }

    private void finalizeAnimation(ModWorld world, long endFullTime, Runnable onComplete) {
        stop(world);
        world.setFullTime(endFullTime);
        if (config.shouldClearWeather()) {
            world.clearWeather();
        }
        if (onComplete != null) {
            onComplete.run();
        }
        if (config.isDawnTitleEnabled() && config.areTitlesEnabled()) {
            for (ModPlayer p : world.getPlayers()) {
                if (!isNpc(p)) {
                    messages.sendTitle(p, "dawn-animation-complete-title", "dawn-animation-complete-subtitle", 10, 40, 10);
                }
            }
        }
        if (config.areSoundsEnabled()) {
            String finalSound = config.getDawnFinalSound();
            for (ModPlayer p : world.getPlayers()) {
                if (!isNpc(p)) {
                    p.playSound(finalSound, 0.6f, 1.1f);
                }
            }
        }
        messages.sendWorldMessage(world, "dawn-animation-complete");
    }

    public void stop(ModWorld world) {
        synchronized (lock) {
            CancellableTask task = activeAnimations.remove(world.getId());
            if (task != null && !task.isCancelled()) {
                task.cancel();
            }
            ModBossBar bar = animationBossBars.remove(world.getId());
            if (bar != null) {
                bar.removeAll();
            }
        }
    }

    public boolean isAnimating(ModWorld world) {
        return activeAnimations.containsKey(world.getId());
    }

    public void handlePlayerJoin(ModPlayer player) {
        if (isNpc(player) || player.getWorld() == null) {
            return;
        }
        ModBossBar bar = animationBossBars.get(player.getWorld().getId());
        if (bar != null) {
            bar.addPlayer(player);
        }
    }

    public void cleanup() {
        synchronized (lock) {
            for (CancellableTask task : activeAnimations.values()) {
                if (!task.isCancelled()) {
                    task.cancel();
                }
            }
            for (ModBossBar bar : animationBossBars.values()) {
                bar.removeAll();
            }
            activeAnimations.clear();
            animationBossBars.clear();
        }
    }

    private boolean isNpc(ModPlayer player) {
        return config.shouldIgnoreNpcs() && hooks != null && hooks.isNpcOrFakePlayer(player);
    }
}
