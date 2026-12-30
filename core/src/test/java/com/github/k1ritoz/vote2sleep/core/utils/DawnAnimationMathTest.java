package com.github.k1ritoz.vote2sleep.core.utils;

import com.github.k1ritoz.vote2sleep.core.utils.DawnAnimationMath.EasingMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DawnAnimationMathTest {
    @Test
    void nextMorningAdvancesMonotonically() {
        long fullTime = 24000L * 5 + 14000L; // Day 5 night
        long next = DawnAnimationMath.computeNextMorningFullTime(fullTime, 1000L);
        assertEquals(24000L * 6 + 1000L, next);
        assertTrue(next > fullTime);
    }

    @Test
    void easingBoundariesAndMonotonicity() {
        for (EasingMode mode : EasingMode.values()) {
            assertEquals(0.0, DawnAnimationMath.applyEasing(0.0, mode), 1e-6);
            assertEquals(1.0, DawnAnimationMath.applyEasing(1.0, mode), 1e-6);
            double prev = 0.0;
            for (int i = 1; i <= 20; i++) {
                double val = DawnAnimationMath.applyEasing(i / 20.0, mode);
                assertTrue(val >= prev - 1e-9, "Easing must be non-decreasing for " + mode);
                prev = val;
            }
        }
    }

    @Test
    void interpolateUsesFullTimeWithoutRewindingDay() {
        long start = 13500L;
        long end = DawnAnimationMath.computeNextMorningFullTime(start, 1000L);
        long mid = DawnAnimationMath.interpolateFullTime(start, end - start, 0.5, EasingMode.LINEAR);
        assertEquals((start + end) / 2, mid);
    }
}
