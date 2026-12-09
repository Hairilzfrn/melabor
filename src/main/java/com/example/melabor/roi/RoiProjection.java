package com.example.melabor.roi;

/** One projected series per month, including month zero. */
public record RoiProjection(
        String id,
        String name,
        int months,
        double returnLow,
        double returnHigh,
        double[] invested,
        double[] conservative,
        double[] average,
        double[] best) {
}
