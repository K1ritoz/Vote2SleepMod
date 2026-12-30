package com.github.k1ritoz.vote2sleep.core.i18n;

import com.github.k1ritoz.vote2sleep.core.config.AutoConfigUpdater;
import com.github.k1ritoz.vote2sleep.core.config.ConfigManager;
import com.github.k1ritoz.vote2sleep.core.config.YamlDocument;
import com.github.k1ritoz.vote2sleep.core.spi.ModCommandSender;
import com.github.k1ritoz.vote2sleep.core.spi.ModHooks;
import com.github.k1ritoz.vote2sleep.core.spi.ModPlayer;
import com.github.k1ritoz.vote2sleep.core.spi.ModWorld;
import com.github.k1ritoz.vote2sleep.core.text.RichText;
import com.github.k1ritoz.vote2sleep.core.text.TextParser;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

public final class MessageManager {
    public static final List<String> BUNDLED_LANGUAGES = List.of("en", "pt_br", "de", "es", "fr", "pl");

    private final Path dataDir;
    private final ConfigManager configManager;
    private final ModHooks hooks;
    private final Logger logger;

    private YamlDocument messages = new YamlDocument();
    private Path messagesFile;
    private String prefix = "&8[&bVote2Sleep&8] &r";
    private String currentLanguage = "en";

    public MessageManager(Path dataDir, ConfigManager configManager, ModHooks hooks, Logger logger) {
        this.dataDir = dataDir;
        this.configManager = configManager;
        this.hooks = hooks;
        this.logger = logger;
    }

    public static String normalizeLanguageCode(String raw) {
        if (raw == null || raw.isBlank()) {
            return "en";
        }
        return raw.trim().toLowerCase(Locale.ROOT).replace('-', '_');
    }

    public List<String> getAvailableLanguages() {
        Set<String> languages = new LinkedHashSet<>(BUNDLED_LANGUAGES);
        var files = dataDir.toFile().listFiles((dir, name) -> name.startsWith("messages_") && name.endsWith(".yml"));
        if (files != null) {
            for (var file : files) {
                String code = file.getName().substring("messages_".length(), file.getName().length() - ".yml".length());
                if (code.matches("[a-z0-9_]+")) {
                    languages.add(code);
                }
            }
        }
        return new ArrayList<>(languages);
    }

    public void load() {
        this.currentLanguage = normalizeLanguageCode(configManager.getLanguage());
        ensureMessagesFile();
        configManager.getAutoUpdater().updateMessagesIfNeeded(currentLanguage);

        try {
            this.messages = YamlDocument.load(messagesFile);
        } catch (IOException e) {
            logger.severe("Could not load messages file " + messagesFile + ": " + e.getMessage());
            this.messages = new YamlDocument();
        }
        this.prefix = getRaw("prefix");
        logger.info("Loaded messages for language: " + currentLanguage);
    }

    private void ensureMessagesFile() {
        String fileName = "messages_" + currentLanguage + ".yml";
        this.messagesFile = dataDir.resolve(fileName);
        if (Files.exists(messagesFile)) {
            return;
        }
        if (copyBundled(fileName, messagesFile)) {
            logger.info("Created " + fileName + " from template");
            return;
        }
        logger.warning("Language file " + fileName + " not found, falling back to English");
        this.currentLanguage = "en";
        this.messagesFile = dataDir.resolve("messages_en.yml");
        if (!Files.exists(messagesFile)) {
            copyBundled("messages_en.yml", messagesFile);
        }
    }

    private boolean copyBundled(String resourceName, Path destination) {
        try (InputStream stream = AutoConfigUpdater.getResourceStream(resourceName)) {
            if (stream == null) {
                return false;
            }
            Files.createDirectories(dataDir);
            Files.copy(stream, destination);
            return true;
        } catch (IOException e) {
            logger.severe("Could not copy " + resourceName + ": " + e.getMessage());
            return false;
        }
    }

    public boolean changeLanguage(String rawLanguage) {
        String newLanguage = normalizeLanguageCode(rawLanguage);
        if (!newLanguage.matches("[a-z0-9_]+")) {
            return false;
        }

        String oldLanguage = this.currentLanguage;
        Path targetFile = dataDir.resolve("messages_" + newLanguage + ".yml");
        if (!Files.exists(targetFile) && !copyBundled("messages_" + newLanguage + ".yml", targetFile)) {
            logger.warning("Language file messages_" + newLanguage + ".yml not found");
            return false;
        }

        try {
            configManager.getAutoUpdater().updateMessagesIfNeeded(newLanguage);
            this.messages = YamlDocument.load(targetFile);
            this.messagesFile = targetFile;
            this.currentLanguage = newLanguage;
            this.prefix = getRaw("prefix");
            logger.info("Changed language from " + oldLanguage + " to " + newLanguage);
            return true;
        } catch (IOException e) {
            logger.warning("Failed to change language to " + newLanguage + ": " + e.getMessage());
            return false;
        }
    }

    public String getCurrentLanguage() {
        return currentLanguage;
    }

    public String getRaw(String key) {
        return messages.getString(key, key);
    }

    public String getRaw(String key, Map<String, String> placeholders) {
        String msg = getRaw(key);
        if (placeholders != null) {
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                msg = msg.replace("{" + entry.getKey() + "}", entry.getValue());
            }
        }
        return msg;
    }

    public RichText format(String key) {
        return TextParser.parse(getRaw(key));
    }

    public RichText format(String key, Map<String, String> placeholders) {
        return TextParser.parse(getRaw(key, placeholders));
    }

    public RichText formatRaw(String raw) {
        return TextParser.parse(raw);
    }

    public void sendMessage(ModCommandSender sender, String key) {
        sendMessage(sender, key, null);
    }

    public void sendMessage(ModCommandSender sender, String key, Map<String, String> placeholders) {
        String raw = getRaw(key, placeholders);
        if (!raw.isEmpty() && !raw.equals(key)) {
            sender.sendChat(TextParser.parse(prefix + raw));
        }
    }

    public void sendRawMessage(ModCommandSender sender, String raw) {
        sender.sendChat(TextParser.parse(raw));
    }

    public void sendWorldMessage(ModWorld world, String key) {
        sendWorldMessage(world, key, null);
    }

    public void sendWorldMessage(ModWorld world, String key, Map<String, String> placeholders) {
        String raw = getRaw(key, placeholders);
        if (raw.isEmpty() || raw.equals(key)) {
            return;
        }
        RichText text = TextParser.parse(prefix + raw);
        for (ModPlayer player : world.getPlayers()) {
            if (hooks != null && hooks.isNpcOrFakePlayer(player)) {
                continue;
            }
            player.sendChat(text);
        }
    }

    public void sendClickableMessage(ModPlayer player, String key, Map<String, String> placeholders,
                                     String clickCommand, String hoverKey) {
        String raw = getRaw(key, placeholders);
        if (raw.isEmpty() || raw.equals(key)) {
            return;
        }
        RichText base = TextParser.parse(prefix + raw);
        String hoverRaw = getRaw(hoverKey);
        RichText hover = hoverRaw.equals(hoverKey) ? null : TextParser.parse(hoverRaw);
        player.sendChat(base.withInteraction(clickCommand, hover));
    }

    public RichText getBossBarTitle(int current, int required) {
        return format("boss-bar-title", Map.of(
                "current", String.valueOf(current),
                "required", String.valueOf(required)
        ));
    }

    public void sendActionBar(ModPlayer player, String key, Map<String, String> placeholders) {
        if (!configManager.isActionBarEnabled()) {
            return;
        }
        String raw = getRaw(key, placeholders);
        if (!raw.isEmpty() && !raw.equals(key)) {
            player.sendActionBar(TextParser.parse(raw));
        }
    }

    public void sendTitle(ModPlayer player, String titleKey, String subtitleKey,
                          int fadeInTicks, int stayTicks, int fadeOutTicks) {
        player.sendTitle(format(titleKey), format(subtitleKey), fadeInTicks, stayTicks, fadeOutTicks);
    }

    public void reload() {
        load();
    }
}
