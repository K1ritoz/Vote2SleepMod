package com.github.k1ritoz.vote2sleep.fabric;

import com.github.k1ritoz.vote2sleep.Vote2Sleep;
import com.github.k1ritoz.vote2sleep.fabric.utils.FabricPlatformHelper;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

/**
 * Fabric main initialization class for MC 1.21
 * Updated for 1.21 with enhanced mod integration and performance improvements
 */
public class Vote2SleepFabric implements ModInitializer {

    private Vote2Sleep vote2Sleep;
    private FabricPlatformHelper platformHelper;

    @Override
    public void onInitialize() {
        // Create platform helper for 1.21
        platformHelper = new FabricPlatformHelper();

        // Initialize the mod
        vote2Sleep = new Vote2Sleep();
        vote2Sleep.initialize(platformHelper);

        // Register commands with enhanced 1.21 support
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            FabricCommands.register(dispatcher);
        });

        // Register events with 1.21 improvements
        FabricEvents.register();

        // Server lifecycle events
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            platformHelper.setServer(server);
            vote2Sleep.getLogger().info("Vote2Sleep initializing for server startup...");
        });

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            vote2Sleep.getLogger().info("Vote2Sleep Fabric 1.21 loaded successfully on server!");
            vote2Sleep.getLogger().info("Running on Minecraft " + server.getVersion() + " with Java " +
                    System.getProperty("java.version"));
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            vote2Sleep.getLogger().info("Vote2Sleep shutting down...");
            if (vote2Sleep != null) {
                vote2Sleep.shutdown();
            }
            platformHelper.shutdown();
        });
        vote2Sleep.getLogger().info("Vote2Sleep Fabric 1.21 initialized successfully!");
    }

    private boolean isModLoaded(String modId) {
        try {
            return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded(modId);
        } catch (Exception e) {
            return false;
        }
    }
}