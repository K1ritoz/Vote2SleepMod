package com.github.k1ritoz.vote2sleep.mc;

import com.github.k1ritoz.vote2sleep.core.spi.CancellableTask;
import com.github.k1ritoz.vote2sleep.core.spi.ModTaskScheduler;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Deterministic server-tick scheduler identical across Fabric, NeoForge, and Forge.
 * Async work (e.g. SQLite writes) runs on a dedicated single-thread daemon executor.
 */
public final class MinecraftTickScheduler implements ModTaskScheduler {
    private final Logger logger;
    private final List<ScheduledEntry> entries = new CopyOnWriteArrayList<>();
    private final ExecutorService asyncExecutor;
    private volatile long currentTick = 0L;

    public MinecraftTickScheduler(Logger logger) {
        this.logger = logger;
        this.asyncExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "vote2sleep-async");
            t.setDaemon(true);
            return t;
        });
    }

    public void onServerTick() {
        currentTick++;
        if (entries.isEmpty()) {
            return;
        }
        List<ScheduledEntry> snapshot = new ArrayList<>(entries);
        for (ScheduledEntry entry : snapshot) {
            if (entry.cancelled.get()) {
                entries.remove(entry);
                continue;
            }
            if (entry.nextTick <= currentTick) {
                try {
                    entry.task.run();
                } catch (Throwable t) {
                    logger.log(Level.WARNING, "Error in Vote2Sleep scheduled task", t);
                }
                if (entry.period > 0 && !entry.cancelled.get()) {
                    entry.nextTick = currentTick + entry.period;
                } else {
                    entries.remove(entry);
                }
            }
        }
    }

    @Override
    public CancellableTask runLater(Runnable task, long delayTicks) {
        ScheduledEntry entry = new ScheduledEntry(task, currentTick + Math.max(0L, delayTicks), 0L);
        entries.add(entry);
        return entry;
    }

    @Override
    public CancellableTask runTimer(Runnable task, long delayTicks, long periodTicks) {
        ScheduledEntry entry = new ScheduledEntry(task, currentTick + Math.max(0L, delayTicks), Math.max(1L, periodTicks));
        entries.add(entry);
        return entry;
    }

    @Override
    public void runAsync(Runnable task) {
        if (!asyncExecutor.isShutdown()) {
            asyncExecutor.submit(() -> {
                try {
                    task.run();
                } catch (Throwable t) {
                    logger.log(Level.WARNING, "Error in Vote2Sleep async task", t);
                }
            });
        }
    }

    public void shutdown() {
        entries.clear();
        asyncExecutor.shutdownNow();
    }

    private static final class ScheduledEntry implements CancellableTask {
        final Runnable task;
        volatile long nextTick;
        final long period;
        final AtomicBoolean cancelled = new AtomicBoolean(false);

        ScheduledEntry(Runnable task, long nextTick, long period) {
            this.task = task;
            this.nextTick = nextTick;
            this.period = period;
        }

        @Override
        public void cancel() {
            cancelled.set(true);
        }

        @Override
        public boolean isCancelled() {
            return cancelled.get();
        }
    }
}
