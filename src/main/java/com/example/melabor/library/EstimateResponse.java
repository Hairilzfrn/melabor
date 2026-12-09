package com.example.melabor.library;

public record EstimateResponse(
        String id,
        boolean canEstimate,
        double amount,
        double low,
        double high,
        String message) {
}
