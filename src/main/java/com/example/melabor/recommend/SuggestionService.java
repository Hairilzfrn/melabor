package com.example.melabor.recommend;

import java.time.LocalDateTime;
import org.springframework.stereotype.Service;

/**
 * Turns an amount plus quiz score into a smooth three-bucket split. The
 * percentage for each bucket is linearly interpolated between a fully
 * conservative anchor and a fully aggressive anchor, so every score produces a
 * slightly different plan instead of a fixed lookup row. Amounts are rounded to
 * the nearest RM5 and the remainder is folded into the largest bucket.
 */
@Service
public class SuggestionService {

    private static final int MIN_SCORE = 6;
    private static final int MAX_SCORE = 18;
    private static final String[] NAMES = {"Risk-free cash", "ASB", "Gold"};
    private static final int[] CONSERVATIVE_ANCHOR = {70, 25, 5};
    private static final int[] AGGRESSIVE_ANCHOR = {10, 55, 35};

    private final RiskScoringService scoringService;
    private final SuggestionHistoryStore historyStore;

    public SuggestionService(RiskScoringService scoringService, SuggestionHistoryStore historyStore) {
        this.scoringService = scoringService;
        this.historyStore = historyStore;
    }

    public AllocationFormula formula() {
        return new AllocationFormula(
                MIN_SCORE,
                MAX_SCORE,
                CONSERVATIVE_ANCHOR,
                AGGRESSIVE_ANCHOR,
                NAMES);
    }

    public SuggestionResult suggest(double amount, int[] answers) {
        if (!Double.isFinite(amount) || amount < 10) {
            throw new IllegalArgumentException("amount must be at least RM10");
        }
        if (amount > 10_000_000) {
            throw new IllegalArgumentException("amount is too large");
        }

        RiskScoringService.ScoreResult score = scoringService.score(answers);
        double t = clamp((score.score() - MIN_SCORE) / (double) (MAX_SCORE - MIN_SCORE));
        int[] percentages = percentagesFor(t);
        int[] rounded = amountsFor(amount, percentages);

        Bucket[] buckets = new Bucket[percentages.length];
        for (int i = 0; i < percentages.length; i++) {
            buckets[i] = new Bucket(NAMES[i], percentages[i], rounded[i]);
        }

        String timestamp = LocalDateTime.now().withNano(0).toString();
        SuggestionRecord record = new SuggestionRecord(
                timestamp,
                round2(amount),
                score.profile(),
                score.score(),
                rounded[0],
                rounded[1],
                rounded[2]);
        historyStore.append(record);

        return new SuggestionResult(timestamp, round2(amount), score.score(), score.profile(), buckets);
    }

    private int[] percentagesFor(double t) {
        double[] raw = new double[NAMES.length];
        double total = 0;
        for (int i = 0; i < NAMES.length; i++) {
            raw[i] = CONSERVATIVE_ANCHOR[i] + (AGGRESSIVE_ANCHOR[i] - CONSERVATIVE_ANCHOR[i]) * t;
            total += raw[i];
        }
        int[] percentages = new int[NAMES.length];
        int sum = 0;
        for (int i = 0; i < raw.length; i++) {
            percentages[i] = (int) Math.round(raw[i] / total * 100.0);
            sum += percentages[i];
        }
        percentages[indexOfMax(percentages)] += 100 - sum;
        return percentages;
    }

    private int[] amountsFor(double amount, int[] percentages) {
        int[] rounded = new int[percentages.length];
        for (int i = 0; i < percentages.length; i++) {
            double raw = amount * percentages[i] / 100.0;
            rounded[i] = (int) (Math.round(raw / 5.0) * 5.0);
        }
        int roundedTotal = 0;
        for (int i = 0; i < rounded.length; i++) {
            roundedTotal += rounded[i];
        }
        int difference = (int) Math.round(amount) - roundedTotal;
        rounded[indexOfMax(rounded)] += difference;
        return rounded;
    }

    private int indexOfMax(int[] values) {
        int best = 0;
        for (int i = 1; i < values.length; i++) {
            if (values[i] > values[best]) {
                best = i;
            }
        }
        return best;
    }

    private double clamp(double value) {
        if (value < 0) {
            return 0;
        }
        if (value > 1) {
            return 1;
        }
        return value;
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
