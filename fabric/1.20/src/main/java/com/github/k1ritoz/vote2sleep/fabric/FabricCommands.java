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
 * Fabric command registration for MC 1.20
 * Updated for improved command system and Text API changes
 */
public class FabricCommands {

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        // Primary command: /sleepvote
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
                        .then(CommandManager.argument("world", StringArgumentType.string())
                                .executes(FabricCommands::executeEnable)))
        );

        // Alias: /sleep
        dispatcher.register(CommandManager.literal("sleep")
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
                        .then(CommandManager.argument("world", StringArgumentType.string())
                                .executes(FabricCommands::executeEnable)))
        );

        // Alias: /vote
        dispatcher.register(CommandManager.literal("vote")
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
                        .then(CommandManager.argument("world", StringArgumentType.string())
                                .executes(FabricCommands::executeEnable)))
        );

        // Short aliases
        dispatcher.register(CommandManager.literal("v2s")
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
                        .then(CommandManager.argument("world", StringArgumentType.string())
                                .executes(FabricCommands::executeEnable)))
        );

        dispatcher.register(CommandManager.literal("sv")
                .executes(FabricCommands::executeVote)
                .then(CommandManager.literal("enable")
                        .requires(source -> source.hasPermissionLevel(2))
                        .executes(FabricCommands::executeEnableCurrent)
                        .then(CommandManager.argument("world", StringArgumentType.string())
                                .executes(FabricCommands::executeEnable)))
        );

        dispatcher.register(CommandManager.literal("nightskip")
                .executes(FabricCommands::executeVote)
                .then(CommandManager.literal("enable")
                        .requires(source -> source.hasPermissionLevel(2))
                        .executes(FabricCommands::executeEnableCurrent)
                        .then(CommandManager.argument("world", StringArgumentType.string())
                                .executes(FabricCommands::executeEnable)))
        );
    }

    private static int executeVote(CommandContext<ServerCommandSource> context) {
        if (!(context.getSource().getEntity() instanceof ServerPlayerEntity)) {
            context.getSource().sendError(Text.literal("This command can only be used by players!"));
            return 0;
        }
        ServerPlayerEntity player = (ServerPlayerEntity) context.getSource().getEntity();
        return CommandHandler.handleVoteCommand(player);
    }

    private static int executeStatus(CommandContext<ServerCommandSource> context) {
        if (!(context.getSource().getEntity() instanceof ServerPlayerEntity)) {
            context.getSource().sendError(Text.literal("This command can only be used by players!"));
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
            context.getSource().sendError(Text.literal("This command can only be used by players!"));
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
}