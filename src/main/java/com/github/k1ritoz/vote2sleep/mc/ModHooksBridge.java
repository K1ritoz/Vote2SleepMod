package com.github.k1ritoz.vote2sleep.mc;

import com.github.k1ritoz.vote2sleep.core.config.ConfigManager;
import com.github.k1ritoz.vote2sleep.core.spi.ModHooks;
import com.github.k1ritoz.vote2sleep.core.spi.ModPlayer;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public final class ModHooksBridge implements ModHooks {
    private static final List<String> FAKE_PLAYER_CLASSES = List.of(
            "net.minecraftforge.common.util.FakePlayer",
            "net.neoforged.neoforge.common.util.FakePlayer",
            "net.fabricmc.fabric.api.entity.FakePlayer"
    );

    private final Supplier<ConfigManager> configSupplier;
    private final List<Class<?>> fakePlayerClasses = new ArrayList<>();

    private volatile boolean drexVanishAbsent = false;
    private volatile Method drexVanishIsVanished = null;

    private volatile boolean vanishModAbsent = false;
    private volatile Method vanishModIsVanished = null;

    public ModHooksBridge(Supplier<ConfigManager> configSupplier) {
        this.configSupplier = configSupplier;
        for (String name : FAKE_PLAYER_CLASSES) {
            try {
                fakePlayerClasses.add(Class.forName(name));
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    public boolean isNpcOrFakePlayer(ModPlayer player) {
        if (player == null) return false;
        ConfigManager cfg = configSupplier.get();
        if (cfg != null && !cfg.shouldIgnoreNpcs()) {
            return false;
        }
        if (player.hasTag("NPC")) {
            return true;
        }
        if (player instanceof MinecraftPlayerAdapter adapter) {
            ServerPlayer sp = adapter.handle();
            for (Class<?> cls : fakePlayerClasses) {
                if (cls.isInstance(sp)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean isVanished(ModPlayer player) {
        if (player == null || isNpcOrFakePlayer(player)) return false;
        ConfigManager cfg = configSupplier.get();
        if (cfg != null && !cfg.shouldIgnoreVanished()) {
            return false;
        }
        if (cfg == null || cfg.isScoreboardTagHooksEnabled()) {
            if (player.hasTag("vanished")) {
                return true;
            }
        }
        if ((cfg == null || cfg.isVanishApiHookEnabled()) && player instanceof MinecraftPlayerAdapter adapter) {
            ServerPlayer sp = adapter.handle();
            if (checkDrexVanish(sp) || checkVanishMod(sp)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public Optional<Boolean> getExternalAfkStatus(ModPlayer player) {
        ConfigManager cfg = configSupplier.get();
        if (cfg != null && cfg.isScoreboardTagHooksEnabled()) {
            if (player.hasTag("afk") || player.hasTag("AFK")) {
                return Optional.of(true);
            }
        }
        return Optional.empty();
    }

    @Override
    public List<String> getActiveHookNames() {
        List<String> names = new ArrayList<>();
        names.add("ScoreboardTags");
        if (!fakePlayerClasses.isEmpty()) {
            names.add("FakePlayer");
        }
        if (drexVanishIsVanished != null) {
            names.add("MeliusVanish");
        }
        if (vanishModIsVanished != null) {
            names.add("Vanishmod");
        }
        return names;
    }

    @Override
    public List<String> getDiagnostics(ModPlayer player) {
        List<String> lines = new ArrayList<>();
        lines.add("&7  Hook &bScoreboardTags&7: " +
                ((player.hasTag("afk") || player.hasTag("AFK")) ? "&cAFK tag" : "&8no afk tag"));
        return lines;
    }

    private boolean checkDrexVanish(ServerPlayer player) {
        if (drexVanishAbsent) {
            return false;
        }
        try {
            if (drexVanishIsVanished == null) {
                Class<?> api = Class.forName("me.drex.vanish.api.VanishAPI");
                drexVanishIsVanished = api.getMethod("isVanished", net.minecraft.world.entity.Entity.class);
            }
            return Boolean.TRUE.equals(drexVanishIsVanished.invoke(null, player));
        } catch (ClassNotFoundException | NoClassDefFoundError ignored) {
            drexVanishAbsent = true;
            return false;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private boolean checkVanishMod(ServerPlayer player) {
        if (vanishModAbsent) {
            return false;
        }
        try {
            if (vanishModIsVanished == null) {
                Class<?> util = Class.forName("redstonedubstep.mods.vanishmod.VanishUtil");
                try {
                    vanishModIsVanished = util.getMethod("isVanished", net.minecraft.world.entity.player.Player.class);
                } catch (NoSuchMethodException ignored) {
                    vanishModIsVanished = util.getMethod("isVanished", ServerPlayer.class);
                }
            }
            return Boolean.TRUE.equals(vanishModIsVanished.invoke(null, player));
        } catch (ClassNotFoundException | NoClassDefFoundError ignored) {
            vanishModAbsent = true;
            return false;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
