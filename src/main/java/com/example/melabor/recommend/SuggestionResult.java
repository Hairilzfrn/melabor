package com.example.melabor.recommend;

public record SuggestionResult(
        String timestamp,
        double amount,
        int score,
        String profile,
        Bucket[] buckets) {
}
