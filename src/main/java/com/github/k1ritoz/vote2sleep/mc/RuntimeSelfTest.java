package com.github.k1ritoz.vote2sleep.mc;

import com.github.k1ritoz.vote2sleep.core.Vote2SleepCore;
import com.github.k1ritoz.vote2sleep.core.spi.BossBarColor;
import com.github.k1ritoz.vote2sleep.core.spi.BossBarStyle;
import com.github.k1ritoz.vote2sleep.core.spi.ModBossBar;
import com.github.k1ritoz.vote2sleep.core.spi.ModCommandSender;
import com.github.k1ritoz.vote2sleep.core.spi.ModPlayer;
import com.github.k1ritoz.vote2sleep.core.spi.ModWorld;
import com.github.k1ritoz.vote2sleep.core.text.RichText;
import com.github.k1ritoz.vote2sleep.core.text.TextParser;
import net.minecraft.server.MinecraftServer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * In-server automated verification hook activated ONLY by -Dvote2sleep.selftest=true.
 * Exercises real Minecraft registries, world time/weather, BossBar, RichText, YAML configs,
 * and console command dispatch inside a real dedicated server, then shuts down cleanly.
 */
public final class RuntimeSelfTest {
    private static final String ENABLED_PROP = "vote2sleep.selftest";

    private RuntimeSelfTest() {
    }

    public static void scheduleIfEnabled(MinecraftServerPlatform platform, Vote2SleepCore core) {
        if (!Boolean.getBoolean(ENABLED_PROP)) {
            return;
        }
        Logger logger = platform.getLogger();
        logger.info("[Vote2Sleep SelfTest] Scheduled runtime verification (20 ticks)...");
        platform.getScheduler().runLater(() -> run(platform, core), 20L);
    }

    private static void run(MinecraftServerPlatform platform, Vote2SleepCore core) {
        Logger logger = platform.getLogger();
        MinecraftServer server = platform.getServer();
        try {
            // 1. Config files exist
            Path dir = platform.getConfigDir();
            assertTrue(Files.exists(dir.resolve("config.yml")), "config.yml missing");
            assertTrue(Files.exists(dir.resolve("worlds.yml")), "worlds.yml missing");
            assertTrue(Files.exists(dir.resolve("messages_en.yml")), "messages_en.yml missing");

            // 2. World resolution
            ModWorld overworld = platform.findWorld("minecraft:overworld");
            assertTrue(overworld != null, "minecraft:overworld not found");

            // 3. RichText + TextComponentConverter
            RichText rich = TextParser.parse("&aHello <gradient:#ff0000:#00ff00>World</gradient>")
                    .withInteraction("/sleep", RichText.plain("Click"));
            assertTrue(TextComponentConverter.toComponent(rich) != null, "TextComponent conversion returned null");

            // 4. Sound & Particle registries
            assertTrue(SoundAndParticleBridge.resolveSound("minecraft:block.note_block.chime") != null, "Sound resolution failed");
            assertTrue(SoundAndParticleBridge.resolveParticle("minecraft:enchant") != null, "Particle resolution failed");

            // 5. BossBar lifecycle
            ModBossBar bar = overworld.createBossBar(TextParser.parse("&eSelfTest"), BossBarColor.BLUE, BossBarStyle.SOLID);
            bar.setProgress(0.5);
            bar.setVisible(true);
            bar.removeAll();

            // 6. Commands & night skip verification
            ModCommandSender fakeConsole = new ModCommandSender() {
                @Override public String getName() { return "SELFTEST"; }
                @Override public boolean isPlayer() { return false; }
                @Override public ModPlayer asPlayer() { return null; }
                @Override public boolean hasPermission(String p) { return true; }
                @Override public void sendChat(RichText text) { logger.info("[SelfTest CMD] " + text.toPlainText()); }
            };

            // Fresh install plug-and-play default: Overworld is pre-enabled, Nether is disabled
            assertTrue(core.getConfigManager().isWorldEnabled("minecraft:overworld"), "Overworld should be enabled by default on fresh install");
            assertTrue(!core.getConfigManager().isWorldEnabled("minecraft:the_nether"), "Nether should remain disabled by default");

            core.getCommandController().execute(fakeConsole, "sleep", new String[]{"stats"});
            core.getCommandController().execute(fakeConsole, "sleep", new String[]{"disable", "minecraft:overworld"});
            assertTrue(!core.getConfigManager().isWorldEnabled("minecraft:overworld"), "World failed to disable");
            core.getCommandController().execute(fakeConsole, "sleep", new String[]{"enable", "minecraft:overworld"});
            assertTrue(core.getConfigManager().isWorldEnabled("minecraft:overworld"), "World failed to enable");

            overworld.setFullTime(14000L);
            assertTrue(core.getVoteService().canSleep(overworld), "canSleep should be true at night");

            core.getCommandController().execute(fakeConsole, "sleep", new String[]{"force", "minecraft:overworld"});
            long afterTime = Math.floorMod(overworld.getFullTime(), 24000L);
            assertTrue(afterTime == 1000L, "Expected morning time 1000 after force skip, got " + afterTime);

            core.getCommandController().execute(fakeConsole, "sleep", new String[]{"language", "pt_br"});
            assertTrue("pt_br".equals(core.getMessageManager().getCurrentLanguage()), "Language switch failed");

            core.getCommandController().execute(fakeConsole, "sleep", new String[]{"disable", "minecraft:overworld"});
            assertTrue(!core.getConfigManager().isWorldEnabled("minecraft:overworld"), "World failed to disable");

            logger.info("[Vote2Sleep SelfTest] ALL CHECKS PASSED on " +
                    platform.getPlatformName() + " " + platform.getMinecraftVersion());
        } catch (Throwable t) {
            logger.log(Level.SEVERE, "[Vote2Sleep SelfTest] FAILED: " + t.getMessage(), t);
            System.exit(1);
        } finally {
            server.halt(false);
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
