package com.github.k1ritoz.vote2sleep.core.config;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Thin YAML wrapper around SnakeYAML supporting nested dot-separated paths
 * as well as literal child keys (e.g. "minecraft:overworld" under "worlds").
 */
public final class YamlDocument {
    private final Map<String, Object> root;

    public YamlDocument() {
        this.root = new LinkedHashMap<>();
    }

    public YamlDocument(Map<String, Object> data) {
        this.root = new LinkedHashMap<>();
        if (data != null) {
            copyDeepInto(data, this.root);
        }
    }

    public static YamlDocument load(Path path) throws IOException {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return load(reader);
        }
    }

    public static YamlDocument load(InputStream stream) {
        return load(new InputStreamReader(stream, StandardCharsets.UTF_8));
    }

    @SuppressWarnings("unchecked")
    public static YamlDocument load(Reader reader) {
        Yaml yaml = createYaml();
        Object loaded = yaml.load(reader);
        if (loaded instanceof Map<?, ?> map) {
            return new YamlDocument((Map<String, Object>) map);
        }
        return new YamlDocument();
    }

    public static YamlDocument parse(String content) {
        Yaml yaml = createYaml();
        Object loaded = yaml.load(content);
        if (loaded instanceof Map<?, ?> map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> typed = (Map<String, Object>) map;
            return new YamlDocument(typed);
        }
        return new YamlDocument();
    }

    private static Yaml createYaml() {
        DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        options.setPrettyFlow(true);
        options.setIndent(2);
        options.setWidth(120);
        return new Yaml(options);
    }

    public Map<String, Object> asMap() {
        return root;
    }

    public boolean isEmpty() {
        return root.isEmpty();
    }

    public Object get(String dotPath) {
        return getBySegments(dotPath.split("\\."));
    }

    public Object getBySegments(String... segments) {
        Map<String, Object> current = root;
        for (int i = 0; i < segments.length; i++) {
            String key = segments[i];
            Object value = current.get(key);
            if (i == segments.length - 1) {
                return value;
            }
            if (value instanceof Map<?, ?> next) {
                @SuppressWarnings("unchecked")
                Map<String, Object> typed = (Map<String, Object>) next;
                current = typed;
            } else {
                return null;
            }
        }
        return null;
    }

    public boolean contains(String dotPath) {
        return containsBySegments(dotPath.split("\\."));
    }

    public boolean containsBySegments(String... segments) {
        Map<String, Object> current = root;
        for (int i = 0; i < segments.length; i++) {
            String key = segments[i];
            if (!current.containsKey(key)) {
                return false;
            }
            if (i == segments.length - 1) {
                return true;
            }
            Object value = current.get(key);
            if (value instanceof Map<?, ?> next) {
                @SuppressWarnings("unchecked")
                Map<String, Object> typed = (Map<String, Object>) next;
                current = typed;
            } else {
                return false;
            }
        }
        return false;
    }

    public void set(String dotPath, Object value) {
        setBySegments(value, dotPath.split("\\."));
    }

    public void setBySegments(Object value, String... segments) {
        Map<String, Object> current = root;
        for (int i = 0; i < segments.length - 1; i++) {
            String key = segments[i];
            Object existing = current.get(key);
            if (existing instanceof Map<?, ?> existingMap) {
                @SuppressWarnings("unchecked")
                Map<String, Object> typed = (Map<String, Object>) existingMap;
                current = typed;
            } else {
                Map<String, Object> created = new LinkedHashMap<>();
                current.put(key, created);
                current = created;
            }
        }
        String leaf = segments[segments.length - 1];
        if (value == null) {
            current.remove(leaf);
        } else {
            current.put(leaf, deepCopyValue(value));
        }
    }

    public String getString(String dotPath, String fallback) {
        Object value = get(dotPath);
        return value == null ? fallback : String.valueOf(value);
    }

    public boolean getBoolean(String dotPath, boolean fallback) {
        return toBoolean(get(dotPath), fallback);
    }

    public boolean getBooleanBySegments(boolean fallback, String... segments) {
        return toBoolean(getBySegments(segments), fallback);
    }

    public int getInt(String dotPath, int fallback) {
        Object value = get(dotPath);
        if (value instanceof Number n) {
            return n.intValue();
        }
        if (value instanceof String s) {
            try {
                return Integer.parseInt(s.trim());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    public long getLong(String dotPath, long fallback) {
        Object value = get(dotPath);
        if (value instanceof Number n) {
            return n.longValue();
        }
        if (value instanceof String s) {
            try {
                return Long.parseLong(s.trim());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    public double getDouble(String dotPath, double fallback) {
        return toDouble(get(dotPath), fallback);
    }

    public double getDoubleBySegments(double fallback, String... segments) {
        return toDouble(getBySegments(segments), fallback);
    }

    public List<String> getStringList(String dotPath) {
        Object value = get(dotPath);
        if (value instanceof List<?> list) {
            List<String> result = new ArrayList<>(list.size());
            for (Object item : list) {
                if (item != null) {
                    result.add(String.valueOf(item));
                }
            }
            return result;
        }
        return Collections.emptyList();
    }

    public Set<String> getChildKeys(String topKey) {
        Object value = root.get(topKey);
        if (value instanceof Map<?, ?> map) {
            Set<String> keys = new LinkedHashSet<>();
            for (Object k : map.keySet()) {
                if (k != null) {
                    keys.add(String.valueOf(k));
                }
            }
            return keys;
        }
        return Collections.emptySet();
    }

    public Set<String> getAllLeafPaths() {
        Set<String> keys = new TreeSet<>();
        collectLeafPaths(root, "", keys);
        return keys;
    }

    public String dumpToString() {
        return createYaml().dump(root);
    }

    public void save(Path path) throws IOException {
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(path, dumpToString(), StandardCharsets.UTF_8);
    }

    private static void collectLeafPaths(Map<?, ?> section, String prefix, Set<String> keys) {
        for (Map.Entry<?, ?> entry : section.entrySet()) {
            String key = String.valueOf(entry.getKey());
            String full = prefix.isEmpty() ? key : prefix + "." + key;
            Object value = entry.getValue();
            if (value instanceof Map<?, ?> child) {
                if (child.isEmpty()) {
                    keys.add(full);
                } else {
                    collectLeafPaths(child, full, keys);
                }
            } else {
                keys.add(full);
            }
        }
    }

    private static boolean toBoolean(Object value, boolean fallback) {
        if (value instanceof Boolean b) {
            return b;
        }
        if (value instanceof String s) {
            if (s.equalsIgnoreCase("true")) return true;
            if (s.equalsIgnoreCase("false")) return false;
        }
        return fallback;
    }

    private static double toDouble(Object value, double fallback) {
        if (value instanceof Number n) {
            return n.doubleValue();
        }
        if (value instanceof String s) {
            try {
                return Double.parseDouble(s.trim());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    private static void copyDeepInto(Map<?, ?> source, Map<String, Object> target) {
        for (Map.Entry<?, ?> entry : source.entrySet()) {
            target.put(String.valueOf(entry.getKey()), deepCopyValue(entry.getValue()));
        }
    }

    private static Object deepCopyValue(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> copy = new LinkedHashMap<>();
            copyDeepInto(map, copy);
            return copy;
        }
        if (value instanceof List<?> list) {
            List<Object> copy = new ArrayList<>(list.size());
            for (Object item : list) {
                copy.add(deepCopyValue(item));
            }
            return copy;
        }
        return value;
    }
}
