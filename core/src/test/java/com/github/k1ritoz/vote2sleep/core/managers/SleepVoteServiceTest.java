package com.github.k1ritoz.vote2sleep.core.managers;

import com.github.k1ritoz.vote2sleep.core.Vote2SleepCore;
import com.github.k1ritoz.vote2sleep.core.spi.*;
import com.github.k1ritoz.vote2sleep.core.text.RichText;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class SleepVoteServiceTest {
    @TempDir
    Path tempDir;

    private FakePlatform platform;
    private FakeWorld overworld;
    private FakePlayer alice;
    private FakePlayer bob;
    private FakePlayer afkPlayer;
    private Vote2SleepCore core;

    @BeforeEach
    void setUp() {
        overworld = new FakeWorld("minecraft:overworld");
        alice = new FakePlayer("Alice", overworld);
        bob = new FakePlayer("Bob", overworld);
        afkPlayer = new FakePlayer("Idle", overworld);
        platform = new FakePlatform(tempDir, overworld);
        overworld.players.addAll(List.of(alice, bob, afkPlayer));
        platform.hooks.afkPlayers.add(afkPlayer.uuid);

        core = new Vote2SleepCore(platform);
        core.start();
        core.getConfigManager().enableWorld("minecraft:overworld");
    }

    @Test
    void excludesAfkPlayerAndSkipsNightAfterCountdown() {
        overworld.fullTime = 14000L; // night
        // 2 eligible players (Alice, Bob) with 50% => 1 required vote
        assertEquals(2, core.getVoteService().getEligiblePlayerCount(overworld));
        assertEquals(1, core.getVoteService().getRequiredVotes(overworld));

        core.getVoteService().startSleepVote(alice);
        assertEquals(1, core.getVoteService().getCurrentVotes(overworld));

        // Advance 3 seconds (60 ticks) + buffer
        platform.scheduler.tick(65);
        assertEquals(25000L, overworld.fullTime); // next morning (1000 of day 1)
    }

    @Test
    void blocksAfkPlayerFromVotingAndHandlesUnvote() {
        overworld.fullTime = 14000L;
        core.getVoteService().startSleepVote(afkPlayer);
        assertFalse(core.getVoteService().hasPlayerVoted(afkPlayer));

        platform.hooks.afkPlayers.clear(); // now 3 eligible -> 2 required
        assertEquals(2, core.getVoteService().getRequiredVotes(overworld));

        core.getVoteService().startSleepVote(alice);
        assertTrue(core.getVoteService().hasPlayerVoted(alice));
        core.getVoteService().unvotePlayer(alice);
        assertFalse(core.getVoteService().hasPlayerVoted(alice));
    }

    @Test
    void stormCanBeSkippedDuringDayAndWeatherClearCancelsVotes() {
        overworld.fullTime = 6000L; // day
        overworld.raining = true;
        platform.hooks.afkPlayers.clear(); // 3 eligible -> 2 required

        assertTrue(core.getVoteService().canSleep(overworld));
        core.getVoteService().startSleepVote(alice);
        assertEquals(1, core.getVoteService().getCurrentVotes(overworld));

        // Weather clears naturally
        overworld.raining = false;
        platform.scheduler.tick(25); // monitor runs every 20 ticks
        assertEquals(0, core.getVoteService().getCurrentVotes(overworld));
    }

    @Test
    void consoleCommandsEnableStatusStatsLanguageForceDisable() {
        FakeSender console = new FakeSender("CONSOLE", true);
        overworld.fullTime = 14000L;

        core.getCommandController().execute(console, "sleep", new String[]{"stats"});
        core.getCommandController().execute(console, "sleep", new String[]{"language", "pt_br"});
        assertEquals("pt_br", core.getMessageManager().getCurrentLanguage());

        core.getCommandController().execute(console, "sleep", new String[]{"status", "minecraft:overworld"});
        core.getCommandController().execute(console, "sleep", new String[]{"force", "minecraft:overworld"});
        assertEquals(25000L, overworld.fullTime);

        core.getCommandController().execute(console, "sleep", new String[]{"disable", "minecraft:overworld"});
        assertFalse(core.getConfigManager().isWorldEnabled("minecraft:overworld"));
    }

    @Test
    void deniesVotingAndCommandsWhenUsePermissionIsRevoked() {
        overworld.fullTime = 14000L;
        alice.permissions = Set.of();

        core.getCommandController().execute(alice, "sleep", new String[]{});
        assertFalse(core.getVoteService().hasPlayerVoted(alice));

        core.getCommandController().execute(alice, "sleep", new String[]{"vote"});
        assertFalse(core.getVoteService().hasPlayerVoted(alice));

        core.getVoteService().startSleepVoteFromBed(alice);
        assertFalse(core.getVoteService().hasPlayerVoted(alice));

        core.getCommandController().execute(alice, "sleep", new String[]{"status"});
        assertTrue(alice.messages.stream().anyMatch(m -> m.toLowerCase().contains("permission")));
    }

    @Test
    void adminAndWildcardPermissionsGrantAdminSubcommands() {
        overworld.fullTime = 14000L;
        FakeSender admin = new FakeSender("Admin", Set.of("vote2sleep.admin"));
        core.getCommandController().execute(admin, "sleep", new String[]{"disable", "minecraft:overworld"});
        assertFalse(core.getConfigManager().isWorldEnabled("minecraft:overworld"));
        core.getCommandController().execute(admin, "sleep", new String[]{"enable", "minecraft:overworld"});
        assertTrue(core.getConfigManager().isWorldEnabled("minecraft:overworld"));

        FakeSender wildcard = new FakeSender("Wild", Set.of("vote2sleep.*"));
        core.getCommandController().execute(wildcard, "sleep", new String[]{"force", "minecraft:overworld"});
        assertEquals(25000L, overworld.fullTime);
    }

    @Test
    void overworldEnabledByDefaultAndDisablePersistsAcrossReload() {
        assertTrue(core.getConfigManager().isWorldEnabled("minecraft:overworld"));
        assertFalse(core.getConfigManager().isWorldEnabled("minecraft:the_nether"));

        core.getConfigManager().disableWorld("minecraft:overworld");
        core.getConfigManager().reload();
        assertFalse(core.getConfigManager().isWorldEnabled("minecraft:overworld"));
    }

    @Test
    void bedInteractionDisabledIsSilentInDisabledWorld() throws Exception {
        core.getConfigManager().disableWorld("minecraft:overworld");
        java.nio.file.Path cfgPath = tempDir.resolve("config.yml");
        String content = java.nio.file.Files.readString(cfgPath).replace("bed-interaction: true", "bed-interaction: false");
        java.nio.file.Files.writeString(cfgPath, content);
        core.getConfigManager().reload();

        alice.messages.clear();
        core.getVoteService().startSleepVoteFromBed(alice);
        assertTrue(alice.messages.isEmpty());
    }

    @Test
    void commandExecutionRefreshesAfkActivity() {
        alice.messages.clear();
        core.getCommandController().execute(alice, "sleep", new String[]{"help"});
        assertTrue(core.getAfkService().getInactiveSeconds(alice) <= 1L);
    }

    // Minimal fakes
    static class FakePlatform implements ServerPlatform {
        final Path dir;
        final FakeWorld world;
        final FakeScheduler scheduler = new FakeScheduler();
        final FakeHooks hooks = new FakeHooks();
        final Logger logger = Logger.getLogger("fake-test");

        FakePlatform(Path dir, FakeWorld world) {
            this.dir = dir;
            this.world = world;
        }

        public String getPlatformName() { return "Test"; }
        public String getModVersion() { return "2.0.0"; }
        public String getMinecraftVersion() { return "1.21.1"; }
        public Path getConfigDir() { return dir; }
        public List<ModWorld> getWorlds() { return List.of(world); }
        public ModWorld findWorld(String key) { return world.getKey().equals(key) ? world : null; }
        public List<ModPlayer> getOnlinePlayers() { return new ArrayList<>(world.players); }
        public ModPlayer findPlayer(String name) {
            return world.players.stream().filter(p -> p.name.equalsIgnoreCase(name)).findFirst().orElse(null);
        }
        public ModPlayer findPlayer(UUID uuid) {
            return world.players.stream().filter(p -> p.uuid.equals(uuid)).findFirst().orElse(null);
        }
        public double getTps() { return 20.0; }
        public ModTaskScheduler getScheduler() { return scheduler; }
        public ModHooks getHooks() { return hooks; }
        public Logger getLogger() { return logger; }
    }

    static class FakeHooks implements ModHooks {
        final Set<UUID> afkPlayers = new HashSet<>();
        public boolean isNpcOrFakePlayer(ModPlayer player) { return false; }
        public boolean isVanished(ModPlayer player) { return false; }
        public Optional<Boolean> getExternalAfkStatus(ModPlayer player) {
            return afkPlayers.contains(player.getUuid()) ? Optional.of(true) : Optional.empty();
        }
        public List<String> getActiveHookNames() { return List.of("FakeAFK"); }
        public List<String> getDiagnostics(ModPlayer player) { return List.of(); }
    }

    static class FakeScheduler implements ModTaskScheduler {
        long currentTick = 0;
        final List<Entry> entries = new CopyOnWriteArrayList<>();

        public CancellableTask runLater(Runnable task, long delayTicks) {
            Entry e = new Entry(task, currentTick + Math.max(0, delayTicks), 0);
            entries.add(e);
            return e;
        }

        public CancellableTask runTimer(Runnable task, long delayTicks, long periodTicks) {
            Entry e = new Entry(task, currentTick + Math.max(0, delayTicks), Math.max(1, periodTicks));
            entries.add(e);
            return e;
        }

        public void runAsync(Runnable task) { task.run(); }

        void tick(int count) {
            for (int i = 0; i < count; i++) {
                currentTick++;
                for (Entry e : new ArrayList<>(entries)) {
                    if (e.cancelled) {
                        entries.remove(e);
                        continue;
                    }
                    if (e.nextRun <= currentTick) {
                        e.run.run();
                        if (e.period > 0 && !e.cancelled) {
                            e.nextRun = currentTick + e.period;
                        } else {
                            entries.remove(e);
                        }
                    }
                }
            }
        }

        static class Entry implements CancellableTask {
            final Runnable run;
            long nextRun;
            final long period;
            boolean cancelled;
            Entry(Runnable run, long nextRun, long period) {
                this.run = run; this.nextRun = nextRun; this.period = period;
            }
            public void cancel() { cancelled = true; }
            public boolean isCancelled() { return cancelled; }
        }
    }

    static class FakeWorld implements ModWorld {
        final String key;
        final UUID id = UUID.randomUUID();
        long fullTime = 0;
        boolean raining;
        boolean thundering;
        final List<FakePlayer> players = new ArrayList<>();

        FakeWorld(String key) { this.key = key; }
        public String getKey() { return key; }
        public UUID getId() { return id; }
        public long getFullTime() { return fullTime; }
        public void setFullTime(long fullTime) { this.fullTime = fullTime; }
        public boolean isRaining() { return raining; }
        public boolean isThundering() { return thundering; }
        public void clearWeather() { raining = false; thundering = false; }
        public List<ModPlayer> getPlayers() { return new ArrayList<>(players); }
        public ModBossBar createBossBar(RichText title, BossBarColor color, BossBarStyle style) { return new FakeBossBar(); }
        public void spawnParticle(String id, double x, double y, double z, int c, double dx, double dy, double dz, double s) {}
        public void strikeVisualLightning(double x, double y, double z) {}
    }

    static class FakeBossBar implements ModBossBar {
        final Set<ModPlayer> players = new HashSet<>();
        public void setTitle(RichText title) {}
        public void setProgress(double progress) {}
        public void setColor(BossBarColor color) {}
        public void setStyle(BossBarStyle style) {}
        public void setVisible(boolean visible) {}
        public void addPlayer(ModPlayer player) { players.add(player); }
        public void removePlayer(ModPlayer player) { players.remove(player); }
        public void removeAll() { players.clear(); }
        public Collection<ModPlayer> getPlayers() { return new ArrayList<>(players); }
    }

    static class FakePlayer implements ModPlayer {
        final UUID uuid = UUID.randomUUID();
        final String name;
        final FakeWorld world;
        final List<String> messages = new ArrayList<>();
        Set<String> permissions = Set.of("vote2sleep.use");

        FakePlayer(String name, FakeWorld world) { this.name = name; this.world = world; }
        public UUID getUuid() { return uuid; }
        public String getName() { return name; }
        public boolean isOnline() { return true; }
        public ModWorld getWorld() { return world; }
        public String getGameModeName() { return "SURVIVAL"; }
        public double getX() { return 0; }
        public double getY() { return 64; }
        public double getZ() { return 0; }
        public float getYaw() { return 0; }
        public float getPitch() { return 0; }
        public boolean hasPermission(String p) { return permissions.contains(p); }
        public void sendChat(RichText text) { messages.add(text.toPlainText()); }
        public void sendActionBar(RichText text) {}
        public void sendTitle(RichText t, RichText s, int fi, int st, int fo) {}
        public void playSound(String soundId, float v, float p) {}
        public void resetTimeSinceRest() {}
        public void healFull() {}
        public void feedFull() {}
    }

    static class FakeSender implements ModCommandSender {
        final String name;
        final boolean op;
        final Set<String> grantedPermissions;
        final List<String> messages = new ArrayList<>();
        FakeSender(String name, boolean op) { this.name = name; this.op = op; this.grantedPermissions = Set.of(); }
        FakeSender(String name, Set<String> grantedPermissions) { this.name = name; this.op = false; this.grantedPermissions = grantedPermissions; }
        public String getName() { return name; }
        public boolean isPlayer() { return false; }
        public ModPlayer asPlayer() { return null; }
        public boolean hasPermission(String p) { return op || grantedPermissions.contains(p); }
        public void sendChat(RichText text) { messages.add(text.toPlainText()); }
    }
}
