package com.github.k1ritoz.vote2sleep.core.spi;

public interface ModTaskScheduler {
    CancellableTask runLater(Runnable task, long delayTicks);

    CancellableTask runTimer(Runnable task, long delayTicks, long periodTicks);

    void runAsync(Runnable task);
}
