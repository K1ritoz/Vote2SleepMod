package com.github.k1ritoz.vote2sleep.fabric;

import com.github.k1ritoz.vote2sleep.Vote2Sleep;
import com.github.k1ritoz.vote2sleep.fabric.utils.FabricPlatformHelper;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

/**
 * Fabric main initialization class for MC 1.20
 */
public class Vote2SleepFabric implements ModInitializer {

    private Vote2Sleep vote2Sleep;
    private FabricPlatformHelper platformHelper;

    @Override
    public void onInitialize() {
        // Create platform helper
        platformHelper = new FabricPlatformHelper();

        // Initialize the mod
        vote2Sleep = new Vote2Sleep();
        vote2Sleep.initialize(platformHelper);

        // Register commands
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            FabricCommands.register(dispatcher);
        });

        // Register events
        FabricEvents.register();

        // Server lifecycle events
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            platformHelper.setServer(server);
        });

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            vote2Sleep.getLogger().info("Vote2Sleep Fabric loaded successfully on server!");
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (vote2Sleep != null) {
                vote2Sleep.shutdown();
            }
            platformHelper.shutdown();
        });

        vote2Sleep.getLogger().info("Vote2Sleep Fabric initialized successfully!");
    }
}