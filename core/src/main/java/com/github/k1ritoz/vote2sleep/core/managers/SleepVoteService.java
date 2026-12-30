package com.github.k1ritoz.vote2sleep.core.managers;

import com.github.k1ritoz.vote2sleep.core.api.events.NightSkipEvent;
import com.github.k1ritoz.vote2sleep.core.api.events.PreNightSkipEvent;
import com.github.k1ritoz.vote2sleep.core.api.events.PreSleepVoteEvent;
import com.github.k1ritoz.vote2sleep.core.api.events.SleepVoteEvent;
import com.github.k1ritoz.vote2sleep.core.api.events.SleepVoteRemovedEvent;
import com.github.k1ritoz.vote2sleep.core.api.events.Vote2SleepEventBus;
import com.github.k1ritoz.vote2sleep.core.config.ConfigManager;
import com.github.k1ritoz.vote2sleep.core.data.SleepVote;
import com.github.k1ritoz.vote2sleep.core.data.VotePosition;
import com.github.k1ritoz.vote2sleep.core.data.WorldVoteState;
import com.github.k1ritoz.vote2sleep.core.i18n.MessageManager;
import com.github.k1ritoz.vote2sleep.core.spi.BossBarColor;
import com.github.k1ritoz.vote2sleep.core.spi.BossBarStyle;
import com.github.k1ritoz.vote2sleep.core.spi.CancellableTask;
import com.github.k1ritoz.vote2sleep.core.spi.ModBossBar;
import com.github.k1ritoz.vote2sleep.core.spi.ModCommandSender;
import com.github.k1ritoz.vote2sleep.core.spi.ModHooks;
import com.github.k1ritoz.vote2sleep.core.spi.ModPlayer;
import com.github.k1ritoz.vote2sleep.core.spi.ModWorld;
import com.github.k1ritoz.vote2sleep.core.spi.ServerPlatform;
import com.github.k1ritoz.vote2sleep.core.utils.DawnAnimationMath;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SleepVoteService {
    private final ServerPlatform platform;
    private final ConfigManager config;
    private final MessageManager messages;
    private final AfkService afkService;
    private final EffectsService effectsService;
    private final DawnAnimationService dawnService;
    private final DatabaseService databaseService;
    private final Vote2SleepEventBus eventBus;

    private final Map<UUID, WorldVoteState> worldStates = new ConcurrentHashMap<>();
    private final Map<UUID, ModBossBar> worldBossBars = new ConcurrentHashMap<>();
    private final Map<UUID, BossBarConfig> bossBarConfigs = new ConcurrentHashMap<>();
    private final Map<UUID, CancellableTask> skipTasks = new ConcurrentHashMap<>();
    private final Map<UUID, CancellableTask> timeoutTasks = new ConcurrentHashMap<>();
    private final Map<UUID, CancellableTask> nightCheckTasks = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastVoteTimes = new ConcurrentHashMap<>();

    public SleepVoteService(ServerPlatform platform, ConfigManager config, MessageManager messages,
                            AfkService afkService, EffectsService effectsService,
                            DawnAnimationService dawnService, DatabaseService databaseService,
                            Vote2SleepEventBus eventBus) {
        this.platform = platform;
        this.config = config;
        this.messages = messages;
        this.afkService = afkService;
        this.effectsService = effectsService;
        this.dawnService = dawnService;
        this.databaseService = databaseService;
        this.eventBus = eventBus;
    }

    public static boolean isNight(ModWorld world) {
        long time = world.getTimeOfDay();
        return time >= 12542L && time <= 23459L;
    }

    public void startSleepVote(ModPlayer player) {
        startSleepVoteInternal(player);
    }

    public void startSleepVoteFromBed(ModPlayer player) {
        if (player == null || !player.isOnline() || isNpc(player)) {
            return;
        }
        if (!config.isBedInteractionEnabled()) {
            if (player.getWorld() != null && config.isWorldEnabled(player.getWorld().getKey())) {
                messages.sendMessage(player, "bed-interaction-disabled");
            }
            return;
        }
        startSleepVoteInternal(player);
    }

    private void startSleepVoteInternal(ModPlayer player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        if (!isNpc(player)) {
            afkService.recordActivity(player);
        }

        ModWorld world = player.getWorld();
        if (world == null || !config.isWorldEnabled(world.getKey())) {
            messages.sendMessage(player, "world-not-enabled");
            return;
        }

        if (dawnService.isAnimating(world)) {
            messages.sendMessage(player, "dawn-animation-active");
            return;
        }

        if (!player.hasPermission("vote2sleep.use")
                && !player.hasPermission("vote2sleep.admin")
                && !player.hasPermission("vote2sleep.*")) {
            messages.sendMessage(player, "no-permission");
            return;
        }

        if (isExemptByRule(player)) {
            messages.sendMessage(player, "player-exempt");
            return;
        }

        if (isAfkVotingBlocked(player)) {
            messages.sendMessage(player, "player-afk");
            return;
        }

        if (!canSleep(world)) {
            messages.sendMessage(player, "cannot-sleep-now");
            return;
        }

        WorldVoteState state = getOrCreateState(world);
        if (state.hasPlayerVoted(player.getUuid())) {
            messages.sendMessage(player, "already-voted");
            return;
        }

        int cooldownSeconds = config.getVoteCooldownSeconds();
        if (cooldownSeconds > 0) {
            long cooldownMs = cooldownSeconds * 1000L;
            long now = System.currentTimeMillis();
            Long last = lastVoteTimes.get(player.getUuid());
            if (last != null && now - last < cooldownMs) {
                long remaining = (long) Math.ceil((cooldownMs - (now - last)) / 1000.0);
                messages.sendMessage(player, "vote-cooldown", Map.of("seconds", String.valueOf(remaining)));
                return;
            }
        }

        SleepVote vote = new SleepVote(
                player.getUuid(),
                player.getName(),
                LocalDateTime.now(),
                new VotePosition(world.getKey(), player.getX(), player.getY(), player.getZ())
        );

        PreSleepVoteEvent preEvent = new PreSleepVoteEvent(player, world, vote);
        eventBus.post(preEvent);
        if (preEvent.isCancelled()) {
            return;
        }

        state.addVote(vote);
        lastVoteTimes.put(player.getUuid(), System.currentTimeMillis());

        int currentVotes = getCurrentVotes(world);
        eventBus.post(new SleepVoteEvent(player, world, vote, currentVotes));

        updateBossBar(world);
        sendVoteMessage(world, player, currentVotes);
        effectsService.playVoteEffects(world, player);

        if (!skipTasks.containsKey(world.getId())) {
            if (areRequirementsMet(world)) {
                scheduleSkip(world);
            } else {
                scheduleVoteMaintenance(world);
            }
        }
    }

    public void removeSleepVote(ModPlayer player) {
        if (player == null || player.getWorld() == null) {
            return;
        }
        removeVoteFromWorld(player, player.getWorld(), true);
    }

    public void unvotePlayer(ModPlayer player) {
        if (player == null || player.getWorld() == null) {
            return;
        }
        WorldVoteState state = worldStates.get(player.getWorld().getId());
        if (state == null || !state.hasPlayerVoted(player.getUuid())) {
            messages.sendMessage(player, "not-voted");
            return;
        }
        removeVoteFromWorld(player, player.getWorld(), true);
    }

    private void removeVoteFromWorld(ModPlayer player, ModWorld world, boolean notifyPlayer) {
        WorldVoteState state = worldStates.get(world.getId());
        if (state == null || !state.hasPlayerVoted(player.getUuid())) {
            return;
        }
        if (dawnService.isAnimating(world)) {
            if (notifyPlayer) {
                messages.sendMessage(player, "dawn-animation-active");
            }
            return;
        }

        SleepVote removed = state.removeVote(player.getUuid());
        if (removed == null) {
            return;
        }

        eventBus.post(new SleepVoteRemovedEvent(player, world, removed));

        if (state.isEmpty()) {
            clearVotes(world);
        } else {
            updateBossBar(world);
            if (!areRequirementsMet(world)) {
                cancelTask(skipTasks, world.getId());
                scheduleVoteMaintenance(world);
            }
        }

        if (notifyPlayer) {
            messages.sendMessage(player, "vote-removed");
        }
    }

    public void forceSkip(ModWorld world, ModCommandSender sender) {
        if (world == null) {
            return;
        }
        boolean wasNight = isNight(world);
        boolean wasStormy = world.isRaining() || world.isThundering();
        List<SleepVote> votes = new ArrayList<>();
        WorldVoteState state = worldStates.get(world.getId());
        if (state != null) {
            votes.addAll(state.getVotes());
        }

        dawnService.stop(world);
        clearVotes(world);
        performSkipActions(world, votes, true, wasNight);
        messages.sendWorldMessage(world, "force-skip-by-admin", Map.of("admin", sender.getName()));
        eventBus.post(new NightSkipEvent(world, votes));
        if (config.isDatabaseEnabled()) {
            databaseService.saveSkipEvent(world, votes, wasNight, wasStormy);
        }
    }

    public void clearVotes(ModWorld world) {
        if (world == null) {
            return;
        }
        UUID id = world.getId();
        cancelTask(skipTasks, id);
        cancelTask(timeoutTasks, id);
        cancelTask(nightCheckTasks, id);

        WorldVoteState state = worldStates.get(id);
        if (state != null) {
            state.clear();
        }
        ModBossBar bar = worldBossBars.get(id);
        if (bar != null) {
            bar.setVisible(false);
            bar.removeAll();
        }
    }

    public void reevaluateVotes(ModWorld world) {
        if (world == null || dawnService.isAnimating(world)) {
            return;
        }
        WorldVoteState state = worldStates.get(world.getId());
        if (state == null || state.isEmpty()) {
            updateBossBar(world);
            return;
        }
        if (getCurrentVotes(world) == 0) {
            clearVotes(world);
            return;
        }
        updateBossBar(world);
        if (areRequirementsMet(world)) {
            if (!skipTasks.containsKey(world.getId())) {
                scheduleSkip(world);
            }
        } else if (skipTasks.containsKey(world.getId())) {
            cancelTask(skipTasks, world.getId());
            scheduleVoteMaintenance(world);
        }
    }

    public void handlePlayerJoin(ModPlayer player) {
        if (player == null) return;
        afkService.recordActivity(player);
        dawnService.handlePlayerJoin(player);
        if (player.getWorld() != null) {
            updateBossBar(player.getWorld());
        }
    }

    public void handlePlayerQuit(ModPlayer player) {
        if (player == null) return;
        afkService.forgetPlayer(player.getUuid());
        lastVoteTimes.remove(player.getUuid());
        if (player.getWorld() != null) {
            removeVoteFromWorld(player, player.getWorld(), false);
            ModBossBar bar = worldBossBars.get(player.getWorld().getId());
            if (bar != null) {
                bar.removePlayer(player);
            }
            reevaluateVotes(player.getWorld());
        }
    }

    public void handleWorldChange(ModPlayer player, ModWorld previousWorld, ModWorld nextWorld) {
        if (previousWorld != null) {
            removeVoteFromWorld(player, previousWorld, false);
            ModBossBar bar = worldBossBars.get(previousWorld.getId());
            if (bar != null) {
                bar.removePlayer(player);
            }
            reevaluateVotes(previousWorld);
        }
        if (nextWorld != null) {
            reevaluateVotes(nextWorld);
        }
    }

    public void handleWeatherClear(ModWorld world) {
        if (world == null || isNight(world)) {
            return;
        }
        WorldVoteState state = worldStates.get(world.getId());
        if (state != null && !state.isEmpty()) {
            clearVotes(world);
            messages.sendWorldMessage(world, "weather-cleared-votes-cancelled");
        }
    }

    public void synchronizeBossBarSettings() {
        for (UUID worldId : new HashSet<>(worldBossBars.keySet())) {
            ModWorld world = findWorldById(worldId);
            if (world != null) {
                updateBossBar(world);
            } else {
                ModBossBar bar = worldBossBars.remove(worldId);
                bossBarConfigs.remove(worldId);
                if (bar != null) {
                    bar.removeAll();
                }
            }
        }
    }

    public void cleanup() {
        for (UUID id : new HashSet<>(skipTasks.keySet())) {
            cancelTask(skipTasks, id);
        }
        for (UUID id : new HashSet<>(timeoutTasks.keySet())) {
            cancelTask(timeoutTasks, id);
        }
        for (UUID id : new HashSet<>(nightCheckTasks.keySet())) {
            cancelTask(nightCheckTasks, id);
        }
        for (ModBossBar bar : worldBossBars.values()) {
            bar.removeAll();
        }
        worldBossBars.clear();
        bossBarConfigs.clear();
        worldStates.clear();
        lastVoteTimes.clear();
    }

    // Scheduling helpers
    private void scheduleVoteMaintenance(ModWorld world) {
        WorldVoteState state = worldStates.get(world.getId());
        if (state == null || state.isEmpty()) {
            return;
        }
        scheduleVoteTimeout(world);
        scheduleNightCheckTask(world);
    }

    private void scheduleNightCheckTask(ModWorld world) {
        cancelTask(nightCheckTasks, world.getId());
        CancellableTask task = platform.getScheduler().runTimer(() -> {
            if (!config.isWorldEnabled(world.getKey())) {
                cancelTask(nightCheckTasks, world.getId());
                return;
            }
            WorldVoteState state = worldStates.get(world.getId());
            if (state == null || state.isEmpty()) {
                cancelTask(nightCheckTasks, world.getId());
                return;
            }
            if (!canSleep(world)) {
                clearVotes(world);
                return;
            }
            reevaluateVotes(world);
        }, 20L, 20L);
        nightCheckTasks.put(world.getId(), task);
    }

    private void scheduleVoteTimeout(ModWorld world) {
        cancelTask(timeoutTasks, world.getId());
        long ticks = config.getVoteTimeoutSeconds() * 20L;
        CancellableTask task = platform.getScheduler().runLater(() -> {
            WorldVoteState state = worldStates.get(world.getId());
            if (state != null && !state.isEmpty()) {
                clearVotes(world);
                messages.sendWorldMessage(world, "vote-timeout");
            }
        }, ticks);
        timeoutTasks.put(world.getId(), task);
    }

    private void scheduleSkip(ModWorld world) {
        cancelTask(skipTasks, world.getId());
        cancelTask(timeoutTasks, world.getId());
        cancelTask(nightCheckTasks, world.getId());

        int delaySeconds = config.getSkipDelaySeconds();
        long delayTicks = Math.max(1L, delaySeconds * 20L);
        if (delaySeconds > 0) {
            String key = isNight(world) ? "skip-countdown" : "storm-skip-countdown";
            messages.sendWorldMessage(world, key, Map.of("seconds", String.valueOf(delaySeconds)));
        }

        CancellableTask task = platform.getScheduler().runLater(() -> {
            try {
                if (!canSleep(world)) {
                    clearVotes(world);
                    return;
                }
                if (areRequirementsMet(world)) {
                    executeSkip(world);
                } else if (getCurrentVotes(world) == 0) {
                    clearVotes(world);
                } else {
                    scheduleVoteMaintenance(world);
                }
            } finally {
                skipTasks.remove(world.getId());
            }
        }, delayTicks);
        skipTasks.put(world.getId(), task);
    }

    private void executeSkip(ModWorld world) {
        if (!canSleep(world) || !areRequirementsMet(world)) {
            return;
        }
        WorldVoteState state = worldStates.get(world.getId());
        if (state == null) return;

        List<SleepVote> eligibleVotes = getEligibleVotes(world, state);
        if (eligibleVotes.isEmpty()) {
            clearVotes(world);
            return;
        }

        PreNightSkipEvent preEvent = new PreNightSkipEvent(world, eligibleVotes);
        eventBus.post(preEvent);
        if (preEvent.isCancelled()) {
            scheduleVoteMaintenance(world);
            return;
        }

        boolean wasNight = isNight(world);
        boolean wasStormy = world.isRaining() || world.isThundering();
        boolean animate = config.isDawnAnimationEnabled() && wasNight && config.isNightSkipAllowed();

        clearVotes(world);
        if (animate) {
            dawnService.startDawnAnimation(world, () -> {
                performSkipActions(world, eligibleVotes, false, true);
                eventBus.post(new NightSkipEvent(world, eligibleVotes));
            });
        } else {
            performSkipActions(world, eligibleVotes, true, wasNight);
            eventBus.post(new NightSkipEvent(world, eligibleVotes));
        }

        if (config.isDatabaseEnabled()) {
            databaseService.saveSkipEvent(world, eligibleVotes, wasNight, wasStormy);
        }
    }

    private void performSkipActions(ModWorld world, List<SleepVote> votes, boolean immediate, boolean wasNight) {
        if (immediate) {
            if (wasNight && config.isNightSkipAllowed()) {
                long nextMorning = DawnAnimationMath.computeNextMorningFullTime(world.getFullTime(), config.getDawnTargetTime());
                world.setFullTime(nextMorning);
            }
            if (config.shouldClearWeather()) {
                world.clearWeather();
            }
        }

        for (SleepVote vote : votes) {
            ModPlayer player = platform.findPlayer(vote.getPlayerUuid());
            if (player != null && player.isOnline()) {
                if (config.shouldResetStatistics()) {
                    player.resetTimeSinceRest();
                }
                if (config.shouldHealPlayers()) {
                    player.healFull();
                }
                if (config.shouldFeedPlayers()) {
                    player.feedFull();
                }
            }
        }

        if (immediate) {
            messages.sendWorldMessage(world, wasNight ? "night-skipped" : "storm-skipped");
            effectsService.playSkipEffects(world, votes, wasNight);
        }
    }

    private void sendVoteMessage(ModWorld world, ModPlayer voter, int currentVotes) {
        int required = getRequiredVotes(world);
        int remaining = Math.max(0, required - currentVotes);
        Map<String, String> placeholders = Map.of(
                "player", voter.getName(),
                "current", String.valueOf(currentVotes),
                "required", String.valueOf(required),
                "remaining", String.valueOf(remaining)
        );
        for (ModPlayer p : getRealPlayers(world)) {
            if (config.isClickableVoteMessageEnabled()) {
                messages.sendClickableMessage(p, "vote-cast", placeholders, "/sleep", "vote-cast-hover");
            } else {
                messages.sendMessage(p, "vote-cast", placeholders);
            }
            messages.sendActionBar(p, "vote-cast-actionbar", placeholders);
        }
    }

    // Queries & calculations
    public boolean canSleep(ModWorld world) {
        if (world == null) return false;
        boolean night = isNight(world);
        boolean stormy = world.isRaining() || world.isThundering();
        return (night && config.isNightSkipAllowed()) || (stormy && config.isStormSkipAllowed());
    }

    public boolean hasPlayerVoted(ModPlayer player) {
        if (player == null || player.getWorld() == null) return false;
        WorldVoteState state = worldStates.get(player.getWorld().getId());
        return state != null && state.hasPlayerVoted(player.getUuid());
    }

    public int getCurrentVotes(ModWorld world) {
        WorldVoteState state = worldStates.get(world.getId());
        if (state == null) return 0;
        return getEligibleVotes(world, state).size();
    }

    public int getRequiredVotes(ModWorld world) {
        int eligible = getEligiblePlayerCount(world);
        if (eligible <= 0) {
            return 0;
        }
        double pct = config.getVotePercentage(world.getKey());
        int required = (int) Math.ceil(eligible * pct);
        required = Math.max(required, config.getMinimumPlayers());
        int max = config.getMaximumPlayers();
        if (max > 0) {
            required = Math.min(required, max);
        }
        return Math.min(required, eligible);
    }

    public int getEligiblePlayerCount(ModWorld world) {
        int count = 0;
        for (ModPlayer p : getRealPlayers(world)) {
            if (!isPlayerExempt(p)) {
                count++;
            }
        }
        return count;
    }

    public List<ModPlayer> getRealPlayers(ModWorld world) {
        ModHooks hooks = platform.getHooks();
        List<ModPlayer> result = new ArrayList<>();
        for (ModPlayer p : world.getPlayers()) {
            if (!config.shouldIgnoreNpcs() || hooks == null || !hooks.isNpcOrFakePlayer(p)) {
                result.add(p);
            }
        }
        return result;
    }

    public boolean isExemptByRule(ModPlayer player) {
        ModHooks hooks = platform.getHooks();
        if (hooks != null) {
            if (config.shouldIgnoreNpcs() && hooks.isNpcOrFakePlayer(player)) return true;
            if (config.shouldIgnoreVanished() && hooks.isVanished(player)) return true;
        }
        if (config.getExemptGameModes().contains(player.getGameModeName())) {
            return true;
        }
        for (String perm : config.getExemptPermissions()) {
            if (player.hasPermission(perm)) {
                return true;
            }
        }
        return false;
    }

    public boolean isPlayerAfk(ModPlayer player) {
        return afkService.isPlayerAfk(player);
    }

    public boolean isPlayerExempt(ModPlayer player) {
        return isExemptByRule(player) || (config.isAfkDetectionEnabled() && isPlayerAfk(player));
    }

    private boolean isNpc(ModPlayer player) {
        ModHooks hooks = platform.getHooks();
        return config.shouldIgnoreNpcs() && hooks != null && hooks.isNpcOrFakePlayer(player);
    }

    private boolean isAfkVotingBlocked(ModPlayer player) {
        return config.shouldPreventAfkVoting() && config.isAfkDetectionEnabled() && isPlayerAfk(player);
    }

    private boolean areRequirementsMet(ModWorld world) {
        int required = getRequiredVotes(world);
        return required > 0 && getCurrentVotes(world) >= required;
    }

    private List<SleepVote> getEligibleVotes(ModWorld world, WorldVoteState state) {
        List<SleepVote> eligible = new ArrayList<>();
        for (SleepVote vote : state.getVotes()) {
            ModPlayer p = platform.findPlayer(vote.getPlayerUuid());
            if (p != null && p.isOnline() && p.getWorld() != null &&
                    world.getId().equals(p.getWorld().getId()) && !isPlayerExempt(p)) {
                eligible.add(vote);
            }
        }
        return eligible;
    }

    private WorldVoteState getOrCreateState(ModWorld world) {
        return worldStates.computeIfAbsent(world.getId(), ignored -> new WorldVoteState(world.getKey(), world.getId()));
    }

    private ModWorld findWorldById(UUID id) {
        for (ModWorld w : platform.getWorlds()) {
            if (w.getId().equals(id)) {
                return w;
            }
        }
        return null;
    }

    private void updateBossBar(ModWorld world) {
        if (!config.isBossBarEnabled()) {
            ModBossBar existing = worldBossBars.remove(world.getId());
            bossBarConfigs.remove(world.getId());
            if (existing != null) {
                existing.removeAll();
            }
            return;
        }

        BossBarColor color = BossBarColor.fromConfig(config.getBossBarColor(), BossBarColor.BLUE);
        BossBarStyle style = BossBarStyle.fromConfig(config.getBossBarStyle(), BossBarStyle.SOLID);
        BossBarConfig desired = new BossBarConfig(color, style);

        ModBossBar bar = worldBossBars.get(world.getId());
        BossBarConfig currentCfg = bossBarConfigs.get(world.getId());
        if (bar == null || !desired.equals(currentCfg)) {
            if (bar != null) {
                bar.removeAll();
            }
            bar = world.createBossBar(messages.getBossBarTitle(0, 1), color, style);
            worldBossBars.put(world.getId(), bar);
            bossBarConfigs.put(world.getId(), desired);
        }

        WorldVoteState state = worldStates.get(world.getId());
        int currentVotes = state == null ? 0 : getCurrentVotes(world);
        int requiredVotes = getRequiredVotes(world);
        if (state == null || state.isEmpty() || currentVotes <= 0 || requiredVotes <= 0) {
            bar.setVisible(false);
            bar.removeAll();
            return;
        }

        bar.setTitle(messages.getBossBarTitle(currentVotes, requiredVotes));
        bar.setProgress(Math.min(1.0, (double) currentVotes / requiredVotes));
        bar.setVisible(true);

        Set<ModPlayer> currentPlayers = new HashSet<>(bar.getPlayers());
        Set<ModPlayer> worldPlayers = new HashSet<>(getRealPlayers(world));
        for (ModPlayer p : worldPlayers) {
            if (!currentPlayers.contains(p)) {
                bar.addPlayer(p);
            }
        }
        for (ModPlayer p : currentPlayers) {
            if (!worldPlayers.contains(p)) {
                bar.removePlayer(p);
            }
        }
    }

    private void cancelTask(Map<UUID, CancellableTask> map, UUID worldId) {
        CancellableTask task = map.remove(worldId);
        if (task != null && !task.isCancelled()) {
            task.cancel();
        }
    }

    private record BossBarConfig(BossBarColor color, BossBarStyle style) {
    }
}
