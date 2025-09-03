package com.github.k1ritoz.vote2sleep.i18n;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.github.k1ritoz.vote2sleep.Vote2Sleep;

import java.io.File;
import java.io.FileReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;

public class TranslationManager {
    private static final Gson GSON = new Gson();
    private static final Type TRANSLATION_TYPE = new TypeToken<Map<String, String>>(){}.getType();

    private Map<String, String> translations = new HashMap<>();
    private String currentLanguage;

    public void load() {
        String language = Vote2Sleep.getInstance().getConfigManager().getLanguage();
        loadTranslations(language);
    }

    private void loadTranslations(String language) {
        this.currentLanguage = language;

        // Try to load from config directory first
        File configDir = Vote2Sleep.getInstance().getPlatformHelper().getConfigDirectory();
        File langFile = new File(configDir, "lang/" + language + ".json");

        if (langFile.exists()) {
            try (FileReader reader = new FileReader(langFile)) {
                translations = GSON.fromJson(reader, TRANSLATION_TYPE);
                Vote2Sleep.getInstance().getLogger().info("Loaded translations from file: " + langFile.getPath());
                return;
            } catch (Exception e) {
                Vote2Sleep.getInstance().getLogger().warn("Failed to load language file: " + langFile.getPath(), e);
            }
        }

        // Fallback to bundled translations
        try (InputStream stream = getClass().getResourceAsStream("/assets/vote2sleep/lang/" + language + ".json")) {
            if (stream != null) {
                try (InputStreamReader reader = new InputStreamReader(stream)) {
                    translations = GSON.fromJson(reader, TRANSLATION_TYPE);
                    Vote2Sleep.getInstance().getLogger().info("Loaded bundled translations for: " + language);
                    return;
                }
            }
        } catch (Exception e) {
            Vote2Sleep.getInstance().getLogger().warn("Failed to load bundled language: " + language, e);
        }

        // Final fallback to English
        if (!language.equals("en_us")) {
            Vote2Sleep.getInstance().getLogger().warn("Language " + language + " not found, falling back to English");
            loadTranslations("en_us");
        } else {
            // Load default English translations
            loadDefaultTranslations();
        }
    }

    private void loadDefaultTranslations() {
        translations.put("vote2sleep.prefix", "§8[§bVote2Sleep§8] §r");
        translations.put("vote2sleep.world_not_enabled", "§cVote2Sleep is not enabled in this world!");
        translations.put("vote2sleep.player_exempt", "§cYou are exempt from sleep voting!");
        translations.put("vote2sleep.cannot_sleep_now", "§cYou can only vote for sleep during night or storms!");
        translations.put("vote2sleep.already_voted", "§cYou have already voted for sleep!");
        translations.put("vote2sleep.no_permission", "§cYou don't have permission to use this command!");
        translations.put("vote2sleep.vote_removed", "§aYour sleep vote has been removed!");
        translations.put("vote2sleep.vote_cast", "§a%d§7/§a%d §7players voted for sleep! §8(§c%d §7remaining)");
        translations.put("vote2sleep.skip_countdown", "§eNight will be skipped in §a%d §eseconds...");
        translations.put("vote2sleep.vote_timeout", "§cSleep vote has timed out!");
        translations.put("vote2sleep.night_skipped", "§aThe night has been skipped! Good morning! §f");
        translations.put("vote2sleep.storm_skipped", "§aThe storm has been cleared! §e☀");
        translations.put("vote2sleep.boss_bar_title", "Sleep Vote: %d/%d");
        translations.put("vote2sleep.status.header", "§b§l=== Vote2Sleep Status ===");
        translations.put("vote2sleep.status.world", "§7World: §e%s");
        translations.put("vote2sleep.status.current_votes", "§7Current Votes: §a%d§7/§a%d");
        translations.put("vote2sleep.status.you_voted", "§7You Voted: %s");
        translations.put("vote2sleep.status.can_sleep", "§7Can Sleep: %s");
        translations.put("vote2sleep.status.progress", "§7Progress: §a%d%%");
        translations.put("vote2sleep.status_yes", "§aYes");
        translations.put("vote2sleep.status_no", "§cNo");
        translations.put("vote2sleep.help.header", "§b§l=== Vote2Sleep Help ===");
        translations.put("vote2sleep.help.vote", "§e/sleepvote §7- Vote to skip night or storm");
        translations.put("vote2sleep.help.status", "§e/sleepvote status §7- Check current vote status");
        translations.put("vote2sleep.help.help", "§e/sleepvote help §7- Show this help message");
        translations.put("vote2sleep.command_not_found", "§cUnknown command. Use /sleepvote help for help.");
        translations.put("vote2sleep.reload_success", "§aVote2Sleep configuration reloaded successfully!");
    }

    public String translate(String key, Object... args) {
        String translation = translations.getOrDefault(key, key);
        if (args.length > 0) {
            try {
                return String.format(translation, args);
            } catch (Exception e) {
                Vote2Sleep.getInstance().getLogger().warn("Failed to format translation: " + key, e);
                return translation;
            }
        }
        return translation;
    }

    public String getCurrentLanguage() {
        return currentLanguage;
    }
}