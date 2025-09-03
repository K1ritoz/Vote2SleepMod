package com.github.k1ritoz.vote2sleep;

import com.github.k1ritoz.vote2sleep.config.ConfigManager;
import com.github.k1ritoz.vote2sleep.i18n.TranslationManager;
import com.github.k1ritoz.vote2sleep.managers.*;
import com.github.k1ritoz.vote2sleep.permissions.PermissionManager;
import com.github.k1ritoz.vote2sleep.utils.PlatformHelper;

public class Vote2Sleep {
    public static final String MOD_ID = "vote2sleep";
    public static final String MOD_NAME = "Vote2Sleep";
    public static final String VERSION = "${version}";

    private static Vote2Sleep instance;

    private ConfigManager configManager;
    private TranslationManager translationManager;
    private PermissionManager permissionManager;
    private VoteManager voteManager;
    private DisplayManager displayManager;
    private EventManager eventManager;
    private PlatformHelper platformHelper;

    public static Vote2Sleep getInstance() {
        return instance;
    }

    public void initialize(PlatformHelper platformHelper) {
        instance = this;
        this.platformHelper = platformHelper;

        // Initialize core components
        this.configManager = new ConfigManager();
        this.translationManager = new TranslationManager();
        this.permissionManager = new PermissionManager();
        this.voteManager = new VoteManager();
        this.displayManager = new DisplayManager();
        this.eventManager = new EventManager();

        // Load configurations
        configManager.load();
        translationManager.load();

        // Initialize managers
        permissionManager.initialize();
        voteManager.initialize();
        displayManager.initialize();
        eventManager.initialize();

        getLogger().info("Vote2Sleep initialized successfully!");
    }

    public void shutdown() {
        if (voteManager != null) voteManager.shutdown();
        if (displayManager != null) displayManager.shutdown();
        if (eventManager != null) eventManager.shutdown();

        getLogger().info("Vote2Sleep shut down successfully!");
    }

    // Getters
    public ConfigManager getConfigManager() { return configManager; }
    public TranslationManager getTranslationManager() { return translationManager; }
    public PermissionManager getPermissionManager() { return permissionManager; }
    public VoteManager getVoteManager() { return voteManager; }
    public DisplayManager getDisplayManager() { return displayManager; }
    public EventManager getEventManager() { return eventManager; }
    public PlatformHelper getPlatformHelper() { return platformHelper; }

    public org.apache.logging.log4j.Logger getLogger() {
        return platformHelper.getLogger();
    }
}