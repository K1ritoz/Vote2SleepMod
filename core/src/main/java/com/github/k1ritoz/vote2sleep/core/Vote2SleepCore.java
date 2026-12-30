package com.github.k1ritoz.vote2sleep.core;

import com.github.k1ritoz.vote2sleep.core.api.Vote2SleepAPI;
import com.github.k1ritoz.vote2sleep.core.api.events.Vote2SleepEventBus;
import com.github.k1ritoz.vote2sleep.core.commands.SleepCommandController;
import com.github.k1ritoz.vote2sleep.core.config.ConfigManager;
import com.github.k1ritoz.vote2sleep.core.i18n.MessageManager;
import com.github.k1ritoz.vote2sleep.core.managers.AfkService;
import com.github.k1ritoz.vote2sleep.core.managers.DatabaseService;
import com.github.k1ritoz.vote2sleep.core.managers.DawnAnimationService;
import com.github.k1ritoz.vote2sleep.core.managers.EffectsService;
import com.github.k1ritoz.vote2sleep.core.managers.SleepVoteService;
import com.github.k1ritoz.vote2sleep.core.spi.CancellableTask;
import com.github.k1ritoz.vote2sleep.core.spi.ModWorld;
import com.github.k1ritoz.vote2sleep.core.spi.ServerPlatform;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class Vote2SleepCore {
    public static final String MOD_ID = "vote2sleep";

    private static volatile Vote2SleepCore instance;

    private final ServerPlatform platform;
    private final ConfigManager configManager;
    private final MessageManager messageManager;
    private final AfkService afkService;
    private final EffectsService effectsService;
    private final DawnAnimationService dawnService;
    private final DatabaseService databaseService;
    private final Vote2SleepEventBus eventBus;
    private final SleepVoteService voteService;
    private final SleepCommandController commandController;
    private final Vote2SleepAPI api;

    private final Map<UUID, Boolean> lastWeatherState = new ConcurrentHashMap<>();
    private CancellableTask monitorTask;

    public Vote2SleepCore(ServerPlatform platform) {
        this.platform = platform;
        this.eventBus = new Vote2SleepEventBus();
        this.configManager = new ConfigManager(platform.getConfigDir(), platform.getLogger());
        this.messageManager = new MessageManager(platform.getConfigDir(), configManager, platform.getHooks(), platform.getLogger());
        this.afkService = new AfkService(configManager, platform.getHooks());
        this.effectsService = new EffectsService(configManager, messageManager, platform.getHooks());
        this.dawnService = new DawnAnimationService(configManager, messageManager, platform.getScheduler(), platform.getHooks(), platform.getLogger());
        this.databaseService = new DatabaseService(platform.getConfigDir(), configManager, platform.getScheduler(), platform.getLogger());
        this.voteService = new SleepVoteService(platform, configManager, messageManager, afkService, effectsService, dawnService, databaseService, eventBus);
        this.commandController = new SleepCommandController(this);
        this.api = new Vote2SleepAPI(this);
    }

    public static Vote2SleepCore getInstance() {
        return instance;
    }

    public void start() {
        instance = this;
        configManager.load();
        messageManager.load();
        databaseService.reload();

        if (monitorTask != null) {
            monitorTask.cancel();
        }
        monitorTask = platform.getScheduler().runTimer(this::tickMonitor, 20L, 20L);

        platform.getLogger().info("Vote2Sleep v" + platform.getModVersion() +
                " enabled on " + platform.getPlatformName() + " (MC " + platform.getMinecraftVersion() +
                ", language=" + messageManager.getCurrentLanguage() + ")");
    }

    private void tickMonitor() {
        afkService.pollMovement(platform.getOnlinePlayers());
        for (ModWorld world : platform.getWorlds()) {
            boolean stormy = world.isRaining() || world.isThundering();
            Boolean previous = lastWeatherState.put(world.getId(), stormy);
            if (Boolean.TRUE.equals(previous) && !stormy) {
                voteService.handleWeatherClear(world);
            }
        }
    }

    public void reload() {
        configManager.reload();
        messageManager.reload();
        databaseService.reload();
        voteService.synchronizeBossBarSettings();
    }

    public void stop() {
        if (monitorTask != null) {
            monitorTask.cancel();
            monitorTask = null;
        }
        dawnService.cleanup();
        voteService.cleanup();
        databaseService.close();
        afkService.clear();
        lastWeatherState.clear();
        eventBus.clear();
        if (instance == this) {
            instance = null;
        }
        platform.getLogger().info("Vote2Sleep shut down.");
    }

    public ServerPlatform getPlatform() { return platform; }
    public ConfigManager getConfigManager() { return configManager; }
    public MessageManager getMessageManager() { return messageManager; }
    public AfkService getAfkService() { return afkService; }
    public EffectsService getEffectsService() { return effectsService; }
    public DawnAnimationService getDawnService() { return dawnService; }
    public DatabaseService getDatabaseService() { return databaseService; }
    public Vote2SleepEventBus getEventBus() { return eventBus; }
    public SleepVoteService getVoteService() { return voteService; }
    public SleepCommandController getCommandController() { return commandController; }
    public Vote2SleepAPI getApi() { return api; }
}
