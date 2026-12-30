package com.github.k1ritoz.vote2sleep.mc;

import com.github.k1ritoz.vote2sleep.core.Vote2SleepCore;
import com.github.k1ritoz.vote2sleep.core.commands.SleepCommandController;
import com.github.k1ritoz.vote2sleep.core.spi.ModCommandSender;
import com.github.k1ritoz.vote2sleep.core.spi.ModPlayer;
import com.github.k1ritoz.vote2sleep.core.text.RichText;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

public final class SleepBrigadierCommands {
    private SleepBrigadierCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, Supplier<Vote2SleepCore> coreSupplier) {
        for (String alias : SleepCommandController.COMMAND_ALIASES) {
            LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(alias)
                    .executes(ctx -> execute(ctx.getSource(), coreSupplier, alias, new String[0]))
                    .then(Commands.argument("arg1", StringArgumentType.word())
                            .suggests((ctx, builder) -> suggest(ctx.getSource(), coreSupplier,
                                    new String[]{builder.getRemaining()}, builder))
                            .executes(ctx -> execute(ctx.getSource(), coreSupplier, alias,
                                    new String[]{StringArgumentType.getString(ctx, "arg1")}))
                            .then(Commands.argument("arg2", StringArgumentType.word())
                                    .suggests((ctx, builder) -> suggest(ctx.getSource(), coreSupplier,
                                            new String[]{StringArgumentType.getString(ctx, "arg1"), builder.getRemaining()}, builder))
                                    .executes(ctx -> execute(ctx.getSource(), coreSupplier, alias,
                                            new String[]{
                                                    StringArgumentType.getString(ctx, "arg1"),
                                                    StringArgumentType.getString(ctx, "arg2")
                                            }))
                                    .then(Commands.argument("arg3", StringArgumentType.greedyString())
                                            .executes(ctx -> execute(ctx.getSource(), coreSupplier, alias,
                                                    new String[]{
                                                            StringArgumentType.getString(ctx, "arg1"),
                                                            StringArgumentType.getString(ctx, "arg2"),
                                                            StringArgumentType.getString(ctx, "arg3")
                                                    })))));
            dispatcher.register(root);
        }
    }

    private static int execute(CommandSourceStack source, Supplier<Vote2SleepCore> coreSupplier,
                               String label, String[] args) {
        Vote2SleepCore core = coreSupplier.get();
        if (core == null) {
            sendFeedback(source, TextComponentConverter.literal("Vote2Sleep is not ready yet."));
            return 0;
        }
        return core.getCommandController().execute(wrapSender(source), label, args);
    }

    private static CompletableFuture<Suggestions> suggest(CommandSourceStack source, Supplier<Vote2SleepCore> coreSupplier,
                                                          String[] args, SuggestionsBuilder builder) {
        Vote2SleepCore core = coreSupplier.get();
        if (core != null) {
            List<String> suggestions = core.getCommandController().suggest(wrapSender(source), args);
            String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
            for (String s : suggestions) {
                if (s.toLowerCase(Locale.ROOT).startsWith(remaining)) {
                    builder.suggest(s);
                }
            }
        }
        return builder.buildFuture();
    }

    private static ModCommandSender wrapSender(CommandSourceStack source) {
        if (source.getEntity() instanceof ServerPlayer player) {
            return new MinecraftPlayerAdapter(player);
        }
        return new ModCommandSender() {
            @Override
            public String getName() {
                return source.getTextName();
            }

            @Override
            public boolean isPlayer() {
                return false;
            }

            @Override
            public ModPlayer asPlayer() {
                return null;
            }

            @Override
            public boolean hasPermission(String permission) {
                return PermissionBridge.hasSourcePermission(source, permission);
            }

            @Override
            public void sendChat(RichText text) {
                sendFeedback(source, TextComponentConverter.toComponent(text));
            }
        };
    }

    private static void sendFeedback(CommandSourceStack source, Component component) {
        //? if >=1.20 {
        source.sendSuccess(() -> component, false);
        //?} else {
        /*source.sendSuccess(component, false);*/
        //?}
    }
}
