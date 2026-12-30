package com.github.k1ritoz.vote2sleep.core.spi;

public interface CancellableTask {
    void cancel();

    boolean isCancelled();
}
