package com.github.k1ritoz.vote2sleep.fabric;

import com.github.k1ritoz.vote2sleep.commands.CommandHandler;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/**
 * Fabric command registration for MC 1.21
 * Enhanced with 1.21.x command system improvements and better permission handling
 */
public class FabricCommands {

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        // Primary command: /sleepvote with enhanced 1.21 structure
        dispatcher.register(CommandManager.literal("sleepvote")
                .executes(FabricCommands::executeVote)
                .then(CommandManager.literal("status")
                        .executes(FabricCommands::executeStatus))
                .then(CommandManager.literal("help")
                        .executes(FabricCommands::executeHelp))
                .then(CommandManager.literal("reload")
                        .requires(source -> source.hasPermissionLevel(2))
                        .executes(FabricCommands::executeReload))
                .then(CommandManager.literal("enable")
                        .requires(source -> source.hasPermissionLevel(2))
                        .executes(FabricCommands::executeEnableCurrent)
                        .then(CommandManager.argument("world", StringArgumentType.greedyString())
                                .executes(FabricCommands::executeEnable)))
                .then(CommandManager.literal("debug")
                        .requires(source -> source.hasPermissionLevel(3))
                        .executes(FabricCommands::executeDebug))
        );

        // Enhanced alias system for 1.21
        registerAliases(dispatcher);
    }

    private static void registerAliases(CommandDispatcher<ServerCommandSource> dispatcher) {
        String[][] aliases = {
                {"sleep", "sleepvote"},
                {"vote", "sleepvote"},
                {"v2s", "sleepvote"},
                {"sv", "sleepvote"},
                {"nightskip", "sleepvote"},
                {"skipnight", "sleepvote"}
        };

        for (String[] alias : aliases) {
            registerAlias(dispatcher, alias[0]);
        }
    }

    private static void registerAlias(CommandDispatcher<ServerCommandSource> dispatcher, String aliasName) {
        dispatcher.register(CommandManager.literal(aliasName)
                .executes(FabricCommands::executeVote)
                .then(CommandManager.literal("status")
                        .executes(FabricCommands::executeStatus))
                .then(CommandManager.literal("help")
                        .executes(FabricCommands::executeHelp))
                .then(CommandManager.literal("reload")
                        .requires(source -> source.hasPermissionLevel(2))
                        .executes(FabricCommands::executeReload))
                .then(CommandManager.literal("enable")
                        .requires(source -> source.hasPermissionLevel(2))
                        .executes(FabricCommands::executeEnableCurrent)
                        .then(CommandManager.argument("world", StringArgumentType.greedyString())
                                .executes(FabricCommands::executeEnable)))
        );
    }

    private static int executeVote(CommandContext<ServerCommandSource> context) {
        if (!(context.getSource().getEntity() instanceof ServerPlayerEntity)) {
            context.getSource().sendError(Text.literal("§cThis command can only be used by players!"));
            return 0;
        }
        ServerPlayerEntity player = (ServerPlayerEntity) context.getSource().getEntity();
        return CommandHandler.handleVoteCommand(player);
    }

    private static int executeStatus(CommandContext<ServerCommandSource> context) {
        if (!(context.getSource().getEntity() instanceof ServerPlayerEntity)) {
            context.getSource().sendError(Text.literal("§cThis command can only be used by players!"));
            return 0;
        }
        ServerPlayerEntity player = (ServerPlayerEntity) context.getSource().getEntity();
        return CommandHandler.handleStatusCommand(player);
    }

    private static int executeHelp(CommandContext<ServerCommandSource> context) {
        Object source = context.getSource().getEntity();
        if (source == null) {
            source = context.getSource(); // Console
        }
        return CommandHandler.handleHelpCommand(source);
    }

    private static int executeReload(CommandContext<ServerCommandSource> context) {
        Object source = context.getSource().getEntity();
        if (source == null) {
            source = context.getSource(); // Console
        }
        return CommandHandler.handleReloadCommand(source);
    }

    private static int executeEnableCurrent(CommandContext<ServerCommandSource> context) {
        if (!(context.getSource().getEntity() instanceof ServerPlayerEntity)) {
            context.getSource().sendError(Text.literal("§cThis command can only be used by players!"));
            return 0;
        }
        ServerPlayerEntity player = (ServerPlayerEntity) context.getSource().getEntity();
        return CommandHandler.handleEnableCommand(player, "current");
    }

    private static int executeEnable(CommandContext<ServerCommandSource> context) {
        Object source = context.getSource().getEntity();
        if (source == null) {
            source = context.getSource(); // Console
        }
        String worldName = StringArgumentType.getString(context, "world");
        return CommandHandler.handleEnableCommand(source, worldName);
    }

    /**
     * New debug command for 1.21 - provides detailed system information
     */
    private static int executeDebug(CommandContext<ServerCommandSource> context) {
        Object source = context.getSource().getEntity();
        if (source == null) {
            source = context.getSource(); // Console
        }

        // Send debug information
        ServerCommandSource commandSource = context.getSource();
        commandSource.sendFeedback(() -> Text.literal("§b=== Vote2Sleep Debug Information ==="), false);
        commandSource.sendFeedback(() -> Text.literal("§7Minecraft Version: §e" + context.getSource().getServer().getVersion()), false);
        commandSource.sendFeedback(() -> Text.literal("§7Java Version: §e" + System.getProperty("java.version")), false);
        commandSource.sendFeedback(() -> Text.literal("§7Fabric Loader: §e" + net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("fabricloader").get().getMetadata().getVersion()), false);
        commandSource.sendFeedback(() -> Text.literal("§7Vote2Sleep Version: §e" + net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("vote2sleep").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("Unknown")), false);

        return 1;
    }
}