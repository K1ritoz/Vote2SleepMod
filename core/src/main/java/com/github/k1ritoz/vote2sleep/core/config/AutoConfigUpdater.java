package com.github.k1ritoz.vote2sleep.core.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Automatically updates config.yml and messages_<lang>.yml:
 * - Preserves user values
 * - Adds new keys from bundled template
 * - Removes obsolete keys from bundled configs/messages
 * - Creates timestamped backups in config/vote2sleep/backups/ ONLY when updates are needed
 * - Supports custom user languages with English fallback
 */
public final class AutoConfigUpdater {
    private static final int MAX_BACKUPS_PER_FILE = 5;
    private static final String BACKUP_FOLDER_NAME = "backups";
    private static final String CONFIG_VERSION_KEY = "config-version";
    private static final String MESSAGE_VERSION_KEY = "message-version";
    private static final String RESOURCE_PREFIX = "vote2sleep/";

    private final Path dataDir;
    private final Logger logger;

    public AutoConfigUpdater(Path dataDir, Logger logger) {
        this.dataDir = dataDir;
        this.logger = logger;
    }

    public boolean updateConfigIfNeeded() {
        try {
            Path userConfig = dataDir.resolve("config.yml");
            if (!Files.exists(userConfig)) {
                return false;
            }
            return updateResourceFileIfNeeded(userConfig, "config.yml", CONFIG_VERSION_KEY, "config.yml");
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Error updating config.yml", e);
            return false;
        }
    }

    public boolean updateMessagesIfNeeded(String language) {
        try {
            String fileName = "messages_" + language + ".yml";
            Path userMessages = dataDir.resolve(fileName);
            if (!Files.exists(userMessages)) {
                return false;
            }
            if (hasResource(fileName)) {
                return updateResourceFileIfNeeded(userMessages, fileName, MESSAGE_VERSION_KEY, fileName);
            }
            return updateCustomMessagesFileIfNeeded(userMessages, language);
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Error updating messages for " + language, e);
            return false;
        }
    }

    boolean updateResourceFileIfNeeded(Path userFile, String resourceName, String versionKey, String backupBaseName)
            throws IOException {
        YamlDocument userDoc = YamlDocument.load(userFile);
        YamlDocument defaultDoc = loadResourceYaml(resourceName);
        if (defaultDoc == null) {
            logger.warning("Could not load default resource '" + resourceName + "' for comparison");
            return false;
        }

        String userVersion = getVersion(userDoc, versionKey);
        String defaultVersion = getVersion(defaultDoc, versionKey);
        Set<String> missingKeys = findMissingKeys(userDoc, defaultDoc);
        Set<String> obsoleteKeys = findObsoleteKeys(userDoc, defaultDoc);
        int versionComparison = compareVersions(userVersion, defaultVersion);
        boolean versionBehind = versionComparison < 0;

        if (versionComparison > 0) {
            logger.warning(backupBaseName + " version " + userVersion +
                    " is newer than bundled version " + defaultVersion + ". Skipping auto-update.");
            return false;
        }

        if (!versionBehind && missingKeys.isEmpty() && obsoleteKeys.isEmpty()) {
            return false;
        }

        if (missingKeys.isEmpty() && obsoleteKeys.isEmpty()) {
            String raw = Files.readString(userFile, StandardCharsets.UTF_8);
            String updated = updateScalarLine(raw, versionKey, quoteIfNumericString(defaultVersion));
            Files.writeString(userFile, updated, StandardCharsets.UTF_8);
            logger.info(backupBaseName + " version updated from " + userVersion + " to " + defaultVersion);
            return true;
        }

        logger.info("Updating " + backupBaseName + " from version " + userVersion + " to " + defaultVersion +
                " (+" + missingKeys.size() + " new, -" + obsoleteKeys.size() + " legacy)");

        Path backupFile = backupFile(userFile, backupBaseName);
        logger.info("Backed up " + backupBaseName + " to: " + backupFile.getFileName());

        YamlDocument merged = new YamlDocument(defaultDoc.asMap());
        transferUserValues(userDoc, merged);
        merged.set(versionKey, defaultVersion);

        String template = readResourceText(resourceName);
        if (template != null && !template.isBlank()) {
            String rendered = applyValuesOntoTemplate(template, merged);
            Files.writeString(userFile, rendered, StandardCharsets.UTF_8);
        } else {
            merged.save(userFile);
        }

        if (!missingKeys.isEmpty()) {
            logger.info(backupBaseName + " added: " + missingKeys);
        }
        if (!obsoleteKeys.isEmpty()) {
            logger.info(backupBaseName + " removed legacy: " + obsoleteKeys);
        }
        return true;
    }

    private boolean updateCustomMessagesFileIfNeeded(Path userFile, String language) throws IOException {
        YamlDocument defaultEn = loadResourceYaml("messages_en.yml");
        if (defaultEn == null) {
            return false;
        }

        YamlDocument userDoc = YamlDocument.load(userFile);
        Set<String> missingKeys = findMissingKeys(userDoc, defaultEn);
        String userVersion = getVersion(userDoc, MESSAGE_VERSION_KEY);
        String defaultVersion = getVersion(defaultEn, MESSAGE_VERSION_KEY);

        if (missingKeys.isEmpty() && compareVersions(userVersion, defaultVersion) >= 0) {
            return false;
        }

        Path backupFile = backupFile(userFile, userFile.getFileName().toString());
        logger.info("Backed up custom language '" + language + "' to: " + backupFile.getFileName());

        for (String key : missingKeys) {
            userDoc.set(key, defaultEn.get(key));
        }
        if (compareVersions(userVersion, defaultVersion) < 0) {
            userDoc.set(MESSAGE_VERSION_KEY, defaultVersion);
        }
        userDoc.save(userFile);

        if (!missingKeys.isEmpty()) {
            logger.info("Custom language '" + language + "' received missing fallback keys: " + missingKeys);
        }
        return true;
    }

    /**
     * Preserves template comments and ordering while substituting user-overridden leaf values.
     * Falls back to plain YAML dump if a list value changed length or shape so the output is always valid YAML.
     */
    private String applyValuesOntoTemplate(String template, YamlDocument merged) {
        String[] lines = template.split("\r?\n", -1);
        List<String> pathStack = new ArrayList<>();
        List<Integer> indentStack = new ArrayList<>();
        StringBuilder out = new StringBuilder(template.length() + 128);

        for (int idx = 0; idx < lines.length; idx++) {
            String line = lines[idx];
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("-")) {
                out.append(line).append('\n');
                continue;
            }

            int colon = trimmed.indexOf(':');
            if (colon <= 0) {
                out.append(line).append('\n');
                continue;
            }

            int indent = countLeadingSpaces(line);
            String key = trimmed.substring(0, colon).trim();
            String rest = trimmed.substring(colon + 1).trim();

            while (!indentStack.isEmpty() && indent <= indentStack.get(indentStack.size() - 1)) {
                indentStack.remove(indentStack.size() - 1);
                pathStack.remove(pathStack.size() - 1);
            }

            if (rest.isEmpty() || rest.startsWith("#")) {
                // Section header
                pathStack.add(key);
                indentStack.add(indent);
                out.append(line).append('\n');
                continue;
            }

            String fullPath = pathStack.isEmpty() ? key : String.join(".", pathStack) + "." + key;
            Object value = merged.get(fullPath);
            if (value == null || value instanceof List<?>) {
                out.append(line).append('\n');
                continue;
            }

            String inlineComment = extractInlineComment(rest);
            String formattedValue = formatScalar(value);
            out.append(" ".repeat(indent))
                    .append(key)
                    .append(": ")
                    .append(formattedValue);
            if (!inlineComment.isEmpty()) {
                out.append("  ").append(inlineComment);
            }
            out.append('\n');
        }

        // Verify the rendered YAML parses cleanly and matches every scalar/list value
        String result = out.toString();
        try {
            YamlDocument reparsed = YamlDocument.parse(result);
            for (String leaf : merged.getAllLeafPaths()) {
                Object expected = merged.get(leaf);
                Object actual = reparsed.get(leaf);
                if (expected instanceof List<?>) {
                    if (!expected.equals(actual)) {
                        return merged.dumpToString();
                    }
                }
            }
            return result;
        } catch (Exception ignored) {
            return merged.dumpToString();
        }
    }

    private static String updateScalarLine(String content, String key, String formattedValue) {
        String[] lines = content.split("\r?\n", -1);
        StringBuilder out = new StringBuilder(content.length() + 16);
        String prefix = key + ":";
        for (String line : lines) {
            if (line.trim().startsWith(prefix) && !line.startsWith(" ")) {
                out.append(key).append(": ").append(formattedValue).append('\n');
            } else {
                out.append(line).append('\n');
            }
        }
        return out.toString();
    }

    private static int countLeadingSpaces(String line) {
        int i = 0;
        while (i < line.length() && line.charAt(i) == ' ') {
            i++;
        }
        return i;
    }

    private static String extractInlineComment(String rest) {
        boolean inDouble = false;
        boolean inSingle = false;
        for (int i = 0; i < rest.length(); i++) {
            char c = rest.charAt(i);
            if (c == '"' && !inSingle) inDouble = !inDouble;
            else if (c == '\'' && !inDouble) inSingle = !inSingle;
            else if (c == '#' && !inDouble && !inSingle) {
                return rest.substring(i).trim();
            }
        }
        return "";
    }

    private static String formatScalar(Object value) {
        if (value instanceof Boolean || value instanceof Number) {
            return String.valueOf(value);
        }
        String s = String.valueOf(value);
        String escaped = s.replace("\\", "\\\\").replace("\"", "\\\"");
        return "\"" + escaped + "\"";
    }

    private static String quoteIfNumericString(String v) {
        return "\"" + v.replace("\"", "\\\"") + "\"";
    }

    private boolean hasResource(String resourceName) {
        try (InputStream stream = getResourceStream(resourceName)) {
            return stream != null;
        } catch (IOException e) {
            return false;
        }
    }

    private YamlDocument loadResourceYaml(String resourceName) {
        try (InputStream stream = getResourceStream(resourceName)) {
            if (stream == null) return null;
            return YamlDocument.load(stream);
        } catch (IOException e) {
            return null;
        }
    }

    private String readResourceText(String resourceName) {
        try (InputStream stream = getResourceStream(resourceName)) {
            if (stream == null) return null;
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    public static InputStream getResourceStream(String resourceName) {
        return AutoConfigUpdater.class.getClassLoader().getResourceAsStream(RESOURCE_PREFIX + resourceName);
    }

    private String getVersion(YamlDocument doc, String key) {
        Object version = doc.get(key);
        return version == null ? "1.0" : String.valueOf(version);
    }

    public int compareVersions(String currentVersion, String defaultVersion) {
        int[] currentParts = parseVersion(currentVersion);
        int[] defaultParts = parseVersion(defaultVersion);
        int maxLength = Math.max(currentParts.length, defaultParts.length);

        for (int i = 0; i < maxLength; i++) {
            int current = i < currentParts.length ? currentParts[i] : 0;
            int latest = i < defaultParts.length ? defaultParts[i] : 0;
            if (current != latest) {
                return Integer.compare(current, latest);
            }
        }
        return 0;
    }

    private int[] parseVersion(String version) {
        String[] parts = version.split("\\.");
        int[] parsed = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            String numericPart = parts[i].replaceAll("[^0-9]", "");
            parsed[i] = numericPart.isEmpty() ? 0 : Integer.parseInt(numericPart);
        }
        return parsed;
    }

    Set<String> findMissingKeys(YamlDocument userDoc, YamlDocument defaultDoc) {
        Set<String> missing = new TreeSet<>();
        Set<String> userKeys = userDoc.getAllLeafPaths();
        for (String key : defaultDoc.getAllLeafPaths()) {
            if (!userKeys.contains(key) && !isVersionKey(key)) {
                missing.add(key);
            }
        }
        return missing;
    }

    Set<String> findObsoleteKeys(YamlDocument userDoc, YamlDocument defaultDoc) {
        Set<String> obsolete = new TreeSet<>();
        Set<String> defaultKeys = defaultDoc.getAllLeafPaths();
        for (String key : userDoc.getAllLeafPaths()) {
            if (!defaultKeys.contains(key) && !isVersionKey(key)) {
                obsolete.add(key);
            }
        }
        return obsolete;
    }

    private boolean isVersionKey(String key) {
        return CONFIG_VERSION_KEY.equals(key) || MESSAGE_VERSION_KEY.equals(key);
    }

    private void transferUserValues(YamlDocument userDoc, YamlDocument target) {
        for (String key : userDoc.getAllLeafPaths()) {
            if (!isVersionKey(key) && target.contains(key)) {
                target.set(key, userDoc.get(key));
            }
        }
    }

    private Path backupFile(Path sourceFile, String fileName) throws IOException {
        Path backupDir = dataDir.resolve(BACKUP_FOLDER_NAME);
        Files.createDirectories(backupDir);

        Path backupFile = backupDir.resolve(fileName + ".backup." + System.currentTimeMillis());
        Files.copy(sourceFile, backupFile, StandardCopyOption.REPLACE_EXISTING);

        cleanupOldBackups(backupDir, fileName);
        return backupFile;
    }

    private void cleanupOldBackups(Path backupDir, String fileName) {
        String prefix = fileName + ".backup.";
        var files = backupDir.toFile().listFiles((dir, name) -> name.startsWith(prefix));
        if (files == null || files.length <= MAX_BACKUPS_PER_FILE) {
            return;
        }
        List<java.io.File> sorted = new ArrayList<>(Arrays.asList(files));
        sorted.sort(Comparator.comparingLong(java.io.File::lastModified).reversed());
        for (int i = MAX_BACKUPS_PER_FILE; i < sorted.size(); i++) {
            try {
                Files.deleteIfExists(sorted.get(i).toPath());
            } catch (IOException e) {
                logger.warning("Could not delete old backup " + sorted.get(i).getName() + ": " + e.getMessage());
            }
        }
    }
}
