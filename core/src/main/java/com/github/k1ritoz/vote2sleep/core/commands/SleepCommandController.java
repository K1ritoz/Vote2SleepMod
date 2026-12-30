package com.github.k1ritoz.vote2sleep.core.commands;

import com.github.k1ritoz.vote2sleep.core.Vote2SleepCore;
import com.github.k1ritoz.vote2sleep.core.spi.ModCommandSender;
import com.github.k1ritoz.vote2sleep.core.spi.ModPlayer;
import com.github.k1ritoz.vote2sleep.core.spi.ModWorld;
import com.github.k1ritoz.vote2sleep.core.text.TextParser;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class SleepCommandController {
    public static final List<String> COMMAND_ALIASES = List.of("sleep", "v2s", "vote2sleep", "sleepvote", "nightskip");

    public static final String PERM_USE = "vote2sleep.use";
    public static final String PERM_ADMIN = "vote2sleep.admin";
    public static final String PERM_WILDCARD = "vote2sleep.*";
    public static final String PERM_ENABLE = "vote2sleep.enable";
    public static final String PERM_DISABLE = "vote2sleep.disable";
    public static final String PERM_RELOAD = "vote2sleep.reload";
    public static final String PERM_STATS = "vote2sleep.stats";
    public static final String PERM_CANCEL = "vote2sleep.cancel";
    public static final String PERM_FORCE = "vote2sleep.force";
    public static final String PERM_CONFIG = "vote2sleep.config";

    private final Vote2SleepCore core;

    public SleepCommandController(Vote2SleepCore core) {
        this.core = core;
    }

    private static boolean hasUsePermission(ModCommandSender sender) {
        return sender.hasPermission(PERM_USE)
                || sender.hasPermission(PERM_ADMIN)
                || sender.hasPermission(PERM_WILDCARD);
    }

    private static boolean hasAdminPermission(ModCommandSender sender, String specificNode) {
        return sender.hasPermission(specificNode)
                || sender.hasPermission(PERM_ADMIN)
                || sender.hasPermission(PERM_WILDCARD);
    }

    public int execute(ModCommandSender sender, String label, String[] args) {
        if (sender.isPlayer()) {
            core.getAfkService().recordActivity(sender.asPlayer());
        }
        if (args == null || args.length == 0) {
            if (sender.isPlayer()) {
                if (!hasUsePermission(sender)) {
                    core.getMessageManager().sendMessage(sender, "no-permission");
                    return 1;
                }
                core.getVoteService().startSleepVote(sender.asPlayer());
            } else {
                sendHelp(sender);
            }
            return 1;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "vote", "v" -> {
                if (!hasUsePermission(sender)) {
                    core.getMessageManager().sendMessage(sender, "no-permission");
                    return 1;
                }
                ModPlayer p = requirePlayer(sender);
                if (p != null) core.getVoteService().startSleepVote(p);
            }
            case "unvote", "leave", "remove" -> {
                if (!hasUsePermission(sender)) {
                    core.getMessageManager().sendMessage(sender, "no-permission");
                    return 1;
                }
                ModPlayer p = requirePlayer(sender);
                if (p != null) core.getVoteService().unvotePlayer(p);
            }
            case "status", "s" -> handleStatus(sender, label, args);
            case "enable" -> handleEnable(sender, label, args);
            case "disable" -> handleDisable(sender, label, args);
            case "reload" -> handleReload(sender);
            case "stats" -> handleStats(sender);
            case "debug" -> handleDebug(sender, args);
            case "cancel" -> handleCancel(sender, label, args);
            case "force" -> handleForce(sender, label, args);
            case "config" -> handleConfig(sender, label, args);
            case "language", "lang" -> handleLanguage(sender, label, args);
            case "help", "?" -> {
                if (!hasUsePermission(sender)) {
                    core.getMessageManager().sendMessage(sender, "no-permission");
                    return 1;
                }
                sendHelp(sender);
            }
            default -> {
                if (!hasUsePermission(sender)) {
                    core.getMessageManager().sendMessage(sender, "no-permission");
                    return 1;
                }
                sendHelp(sender);
            }
        }
        return 1;
    }

    public List<String> suggest(ModCommandSender sender, String[] args) {
        if (args.length <= 1) {
            String prefix = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
            List<String> subs = new ArrayList<>();
            if (hasUsePermission(sender)) {
                subs.addAll(List.of("vote", "unvote", "status", "help"));
            }
            if (hasAdminPermission(sender, PERM_ENABLE)) subs.add("enable");
            if (hasAdminPermission(sender, PERM_DISABLE)) subs.add("disable");
            if (hasAdminPermission(sender, PERM_RELOAD)) subs.add("reload");
            if (hasAdminPermission(sender, PERM_STATS)) subs.add("stats");
            if (hasAdminPermission(sender, PERM_CANCEL)) subs.add("cancel");
            if (hasAdminPermission(sender, PERM_FORCE)) subs.add("force");
            if (hasAdminPermission(sender, PERM_CONFIG)) subs.add("config");
            if (hasAdminPermission(sender, PERM_ADMIN)) {
                subs.add("debug");
                subs.add("language");
            }
            return subs.stream().filter(s -> s.startsWith(prefix)).toList();
        }

        if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            String prefix = args[1].toLowerCase(Locale.ROOT);
            if (sub.equals("config") && hasAdminPermission(sender, PERM_CONFIG)) {
                return List.of("vote-percentage", "min-players", "max-players").stream()
                        .filter(s -> s.startsWith(prefix)).toList();
            }
            if ((sub.equals("language") || sub.equals("lang")) && hasAdminPermission(sender, PERM_ADMIN)) {
                return core.getMessageManager().getAvailableLanguages().stream()
                        .filter(s -> s.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
            }
            if (sub.equals("debug") && hasAdminPermission(sender, PERM_ADMIN)) {
                return core.getPlatform().getOnlinePlayers().stream()
                        .map(ModPlayer::getName)
                        .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
            }
            if ((sub.equals("status") && hasUsePermission(sender))
                    || (sub.equals("enable") && hasAdminPermission(sender, PERM_ENABLE))
                    || (sub.equals("disable") && hasAdminPermission(sender, PERM_DISABLE))
                    || (sub.equals("cancel") && hasAdminPermission(sender, PERM_CANCEL))
                    || (sub.equals("force") && hasAdminPermission(sender, PERM_FORCE))) {
                return core.getPlatform().getWorlds().stream()
                        .map(ModWorld::getKey)
                        .filter(k -> k.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
            }
        }
        return List.of();
    }

    private ModPlayer requirePlayer(ModCommandSender sender) {
        if (!sender.isPlayer()) {
            sender.sendChat(TextParser.parse("&cThis command can only be used by players!"));
            return null;
        }
        return sender.asPlayer();
    }

    private ModWorld resolveWorld(ModCommandSender sender, String label, String[] args, String sub) {
        if (args.length >= 2) {
            ModWorld found = core.getPlatform().findWorld(args[1]);
            if (found == null) {
                sender.sendChat(TextParser.parse("&cWorld not found: &e" + args[1]));
            }
            return found;
        }
        if (sender.isPlayer()) {
            return sender.asPlayer().getWorld();
        }
        sender.sendChat(TextParser.parse("&cUsage from console: /" + label + " " + sub + " <world>"));
        return null;
    }

    private void handleStatus(ModCommandSender sender, String label, String[] args) {
        if (!hasUsePermission(sender)) {
            core.getMessageManager().sendMessage(sender, "no-permission");
            return;
        }
        ModWorld world = resolveWorld(sender, label, args, "status");
        if (world == null) return;
        if (!core.getConfigManager().isWorldEnabled(world.getKey())) {
            core.getMessageManager().sendMessage(sender, "world-not-enabled");
            return;
        }
        int current = core.getApi().getCurrentVotes(world);
        int required = core.getApi().getRequiredVotes(world);
        boolean canSleep = core.getApi().canSleep(world);
        double progress = core.getApi().getVoteProgress(world);

        sender.sendChat(core.getMessageManager().format("status.header"));
        sender.sendChat(core.getMessageManager().format("status.world", Map.of("world", world.getKey())));
        sender.sendChat(core.getMessageManager().format("status.current-votes",
                Map.of("current", String.valueOf(current), "required", String.valueOf(required))));
        if (sender.isPlayer()) {
            boolean voted = core.getApi().hasPlayerVoted(sender.asPlayer());
            String statusVal = core.getMessageManager().getRaw(voted ? "status-yes" : "status-no");
            sender.sendChat(core.getMessageManager().format("status.you-voted", Map.of("status", statusVal)));
        }
        String canSleepVal = core.getMessageManager().getRaw(canSleep ? "status-yes" : "status-no");
        sender.sendChat(core.getMessageManager().format("status.can-sleep", Map.of("status", canSleepVal)));
        sender.sendChat(core.getMessageManager().format("status.progress",
                Map.of("progress", String.valueOf(Math.round(progress * 100)))));
    }

    private void handleEnable(ModCommandSender sender, String label, String[] args) {
        if (!hasAdminPermission(sender, PERM_ENABLE)) {
            core.getMessageManager().sendMessage(sender, "no-permission");
            return;
        }
        ModWorld world = resolveWorld(sender, label, args, "enable");
        if (world == null) return;
        if (core.getConfigManager().isWorldEnabled(world.getKey())) {
            core.getMessageManager().sendMessage(sender, "already-enabled");
        } else {
            core.getConfigManager().enableWorld(world.getKey());
            core.getMessageManager().sendMessage(sender, "world-enabled", Map.of("world", world.getKey()));
        }
    }

    private void handleDisable(ModCommandSender sender, String label, String[] args) {
        if (!hasAdminPermission(sender, PERM_DISABLE)) {
            core.getMessageManager().sendMessage(sender, "no-permission");
            return;
        }
        ModWorld world = resolveWorld(sender, label, args, "disable");
        if (world == null) return;
        if (!core.getConfigManager().isWorldEnabled(world.getKey())) {
            core.getMessageManager().sendMessage(sender, "already-disabled");
        } else {
            core.getConfigManager().disableWorld(world.getKey());
            core.getVoteService().clearVotes(world);
            core.getMessageManager().sendMessage(sender, "world-disabled", Map.of("world", world.getKey()));
        }
    }

    private void handleReload(ModCommandSender sender) {
        if (!hasAdminPermission(sender, PERM_RELOAD)) {
            core.getMessageManager().sendMessage(sender, "no-permission");
            return;
        }
        core.reload();
        core.getVoteService().synchronizeBossBarSettings();
        core.getMessageManager().sendMessage(sender, "reload-success");
    }

    private void handleStats(ModCommandSender sender) {
        if (!hasAdminPermission(sender, PERM_STATS)) {
            core.getMessageManager().sendMessage(sender, "no-permission");
            return;
        }
        sender.sendChat(core.getMessageManager().format("stats.header"));
        sender.sendChat(core.getMessageManager().format("stats.plugin-version",
                Map.of("version", core.getPlatform().getModVersion())));
        sender.sendChat(core.getMessageManager().format("stats.platform",
                Map.of("platform", core.getPlatform().getPlatformName() + " " + core.getPlatform().getMinecraftVersion())));
        sender.sendChat(core.getMessageManager().format("stats.enabled-worlds",
                Map.of("count", String.valueOf(core.getConfigManager().getEnabledWorlds().size()))));
        sender.sendChat(core.getMessageManager().format("stats.server-tps",
                Map.of("tps", String.format(Locale.ROOT, "%.2f", core.getPlatform().getTps()))));
        String dbVal = core.getMessageManager().getRaw(core.getDatabaseService().isEnabled() ? "status-yes" : "status-no");
        sender.sendChat(core.getMessageManager().format("stats.database-status", Map.of("status", dbVal)));
    }

    private void handleDebug(ModCommandSender sender, String[] args) {
        if (!hasAdminPermission(sender, PERM_ADMIN)) {
            core.getMessageManager().sendMessage(sender, "no-permission");
            return;
        }
        ModPlayer target = null;
        if (args.length >= 2) {
            target = core.getPlatform().findPlayer(args[1]);
            if (target == null) {
                sender.sendChat(TextParser.parse("&cPlayer not found or offline: &e" + args[1]));
                return;
            }
        } else if (sender.isPlayer()) {
            target = sender.asPlayer();
        }

        core.getMessageManager().sendRawMessage(sender, "&b&l=== Vote2Sleep Diagnostics ===");
        core.getMessageManager().sendRawMessage(sender,
                "&7Version: &e" + core.getPlatform().getModVersion() +
                " &8| &7Platform: &e" + core.getPlatform().getPlatformName() +
                " &8| &7MC: &e" + core.getPlatform().getMinecraftVersion());
        core.getMessageManager().sendRawMessage(sender,
                "&7Hooks: &e" + core.getPlatform().getHooks().getActiveHookNames() +
                " &8| &7Enabled worlds: &e" + core.getConfigManager().getEnabledWorlds());

        if (target != null && target.getWorld() != null) {
            ModWorld world = target.getWorld();
            core.getMessageManager().sendRawMessage(sender,
                    "&7World: &e" + world.getKey() +
                    " &8| &7Enabled: " + (core.getConfigManager().isWorldEnabled(world.getKey()) ? "&aYES" : "&cNO") +
                    " &8| &7CanSleep: " + (core.getVoteService().canSleep(world) ? "&aYES" : "&cNO"));
            core.getMessageManager().sendRawMessage(sender,
                    "&7Votes: &a" + core.getVoteService().getCurrentVotes(world) +
                    "&7/&a" + core.getVoteService().getRequiredVotes(world) +
                    " &8| &7Eligible: &e" + core.getVoteService().getEligiblePlayerCount(world) +
                    " &8| &7Time: &e" + world.getTimeOfDay() + " &7(full: &e" + world.getFullTime() + "&7)");
            core.getMessageManager().sendRawMessage(sender,
                    "&7Player &e" + target.getName() + "&7 (&f" + target.getGameModeName() + "&7)" +
                    " &8| &7ExemptByRule: " + (core.getVoteService().isExemptByRule(target) ? "&eYES" : "&aNO") +
                    " &8| &7Voted: " + (core.getVoteService().hasPlayerVoted(target) ? "&aYES" : "&7NO"));
            for (String line : core.getAfkService().getDiagnostics(target)) {
                core.getMessageManager().sendRawMessage(sender, line);
            }
        } else {
            core.getMessageManager().sendRawMessage(sender, "&7Tip: Pass a player name for per-player AFK/FakePlayer/vanish checks.");
        }
    }

    private void handleCancel(ModCommandSender sender, String label, String[] args) {
        if (!hasAdminPermission(sender, PERM_CANCEL)) {
            core.getMessageManager().sendMessage(sender, "no-permission");
            return;
        }
        ModWorld world = resolveWorld(sender, label, args, "cancel");
        if (world == null) return;
        core.getVoteService().clearVotes(world);
        core.getMessageManager().sendWorldMessage(world, "votes-cancelled-by-admin", Map.of("admin", sender.getName()));
    }

    private void handleForce(ModCommandSender sender, String label, String[] args) {
        if (!hasAdminPermission(sender, PERM_FORCE)) {
            core.getMessageManager().sendMessage(sender, "no-permission");
            return;
        }
        ModWorld world = resolveWorld(sender, label, args, "force");
        if (world == null) return;
        core.getVoteService().forceSkip(world, sender);
    }

    private void handleConfig(ModCommandSender sender, String label, String[] args) {
        if (!hasAdminPermission(sender, PERM_CONFIG)) {
            core.getMessageManager().sendMessage(sender, "no-permission");
            return;
        }
        if (args.length < 2) {
            sender.sendChat(TextParser.parse("&cUsage: /" + label + " config <setting> [value]"));
            sender.sendChat(TextParser.parse("&7Available settings: vote-percentage, min-players, max-players"));
            return;
        }
        ModPlayer player = requirePlayer(sender);
        if (player == null || player.getWorld() == null) return;
        ModWorld world = player.getWorld();
        String setting = args[1].toLowerCase(Locale.ROOT);
        if (args.length == 2) {
            switch (setting) {
                case "vote-percentage" -> sender.sendChat(TextParser.parse(
                        "&7Vote percentage for &e" + world.getKey() + "&7: &a" +
                        (core.getConfigManager().getVotePercentage(world.getKey()) * 100) + "%"));
                case "min-players" -> sender.sendChat(TextParser.parse(
                        "&7Minimum players: &a" + core.getConfigManager().getMinimumPlayers()));
                case "max-players" -> {
                    int max = core.getConfigManager().getMaximumPlayers();
                    sender.sendChat(TextParser.parse("&7Maximum players: &a" + (max == -1 ? "unlimited" : max)));
                }
                default -> sender.sendChat(TextParser.parse("&cUnknown setting: " + setting));
            }
        } else if (setting.equals("vote-percentage")) {
            try {
                double pct = Double.parseDouble(args[2]);
                if (pct < 0.1 || pct > 1.0) {
                    sender.sendChat(TextParser.parse("&cVote percentage must be between 0.1 and 1.0"));
                    return;
                }
                core.getConfigManager().setVotePercentage(world.getKey(), pct);
                sender.sendChat(TextParser.parse(
                        "&aVote percentage for &e" + world.getKey() + "&a set to &e" + (pct * 100) + "%"));
            } catch (NumberFormatException e) {
                sender.sendChat(TextParser.parse("&cInvalid number: " + args[2]));
            }
        } else {
            sender.sendChat(TextParser.parse("&cSetting &e" + setting + "&c cannot be modified in-game"));
        }
    }

    private void handleLanguage(ModCommandSender sender, String label, String[] args) {
        if (!hasAdminPermission(sender, PERM_ADMIN)) {
            core.getMessageManager().sendMessage(sender, "no-permission");
            return;
        }
        List<String> available = core.getMessageManager().getAvailableLanguages();
        String joined = String.join(", ", available);
        if (args.length < 2) {
            sender.sendChat(TextParser.parse("&7Current language: &e" + core.getMessageManager().getCurrentLanguage()));
            sender.sendChat(TextParser.parse("&7Available languages: &a" + joined));
            sender.sendChat(TextParser.parse("&7Usage: &e/" + label + " language <" + String.join("|", available) + ">"));
            return;
        }
        String newLang = args[1].trim().toLowerCase(Locale.ROOT).replace('-', '_');
        if (!newLang.matches("[a-z0-9_]+") || !available.contains(newLang)) {
            sender.sendChat(TextParser.parse("&cInvalid language! Available: " + joined));
            return;
        }
        if (core.getMessageManager().changeLanguage(newLang)) {
            sender.sendChat(TextParser.parse("&aLanguage changed to: " + newLang));
            sender.sendChat(TextParser.parse("&7Note: This change is temporary. Update config.yml to make it permanent."));
        } else {
            sender.sendChat(TextParser.parse("&cFailed to change language to: " + newLang));
        }
    }

    private void sendHelp(ModCommandSender sender) {
        sender.sendChat(core.getMessageManager().format("help.header"));
        if (hasUsePermission(sender)) {
            sender.sendChat(core.getMessageManager().format("help.vote"));
            sender.sendChat(core.getMessageManager().format("help.unvote"));
            sender.sendChat(core.getMessageManager().format("help.status"));
        }
        if (hasAdminPermission(sender, PERM_ENABLE)) sender.sendChat(core.getMessageManager().format("help.enable"));
        if (hasAdminPermission(sender, PERM_DISABLE)) sender.sendChat(core.getMessageManager().format("help.disable"));
        if (hasAdminPermission(sender, PERM_RELOAD)) sender.sendChat(core.getMessageManager().format("help.reload"));
        if (hasAdminPermission(sender, PERM_STATS)) sender.sendChat(core.getMessageManager().format("help.stats"));
        if (hasAdminPermission(sender, PERM_CANCEL)) sender.sendChat(core.getMessageManager().format("help.cancel"));
        if (hasAdminPermission(sender, PERM_FORCE)) sender.sendChat(core.getMessageManager().format("help.force"));
        if (hasAdminPermission(sender, PERM_ADMIN)) {
            sender.sendChat(core.getMessageManager().format("help.debug"));
            String langs = String.join("|", core.getMessageManager().getAvailableLanguages());
            sender.sendChat(TextParser.parse("&e/sleep language <" + langs + "> &7- Change language"));
        }
        sender.sendChat(core.getMessageManager().format("help.help"));
    }
}
