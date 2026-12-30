package com.github.k1ritoz.vote2sleep.core.spi;

public enum BossBarStyle {
    SOLID, SEGMENTED_6, SEGMENTED_10, SEGMENTED_12, SEGMENTED_20;

    public static BossBarStyle fromConfig(String value, BossBarStyle fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return BossBarStyle.valueOf(value.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }
}
