package com.example.melabor.recommend;

/**
 * The two anchor splits that drive the continuous allocation formula. The
 * percentages are interpolated by quiz position and the profile label is only
 * used for the badge.
 */
public record AllocationFormula(
        int minScore,
        int maxScore,
        int[] conservativePct,
        int[] aggressivePct,
        String[] bucketNames) {
}
