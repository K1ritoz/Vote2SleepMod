package com.github.k1ritoz.vote2sleep.core.spi;

import java.util.List;
import java.util.Optional;

public interface ModHooks {
    boolean isNpcOrFakePlayer(ModPlayer player);

    boolean isVanished(ModPlayer player);

    Optional<Boolean> getExternalAfkStatus(ModPlayer player);

    List<String> getActiveHookNames();

    List<String> getDiagnostics(ModPlayer player);
}
