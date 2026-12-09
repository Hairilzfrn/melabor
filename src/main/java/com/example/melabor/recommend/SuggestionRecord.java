package com.example.melabor.recommend;

public record SuggestionRecord(
        String timestamp,
        double amount,
        String profile,
        int score,
        int riskFreeAmt,
        int asbAmt,
        int goldAmt) {
}
