package com.github.k1ritoz.vote2sleep.utils;

public class TimeUtils {
    public static boolean isNight(long worldTime) {
        // Normalize time to 0-23999 range
        long time = worldTime % 24000;
        // Night is from 12542 to 23459
        return time >= 12542 && time <= 23459;
    }

    public static boolean isDay(long worldTime) {
        return !isNight(worldTime);
    }

    public static String formatTime(long worldTime) {
        long time = worldTime % 24000;
        int hours = (int) (time / 1000 + 6) % 24;
        int minutes = (int) ((time % 1000) * 60 / 1000);
        return String.format("%02d:%02d", hours, minutes);
    }
}