package com.github.k1ritoz.vote2sleep.core.spi;

public enum BossBarColor {
    PINK, BLUE, RED, GREEN, YELLOW, PURPLE, WHITE;

    public static BossBarColor fromConfig(String value, BossBarColor fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return BossBarColor.valueOf(value.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }
}
