package com.example.melabor.recommend;

import com.example.melabor.model.RiskAnswer;
import org.springframework.stereotype.Component;

/**
 * Turns the six quiz answers (1-3 points each) into a score from 6 to 18 and a
 * risk profile label. The label is only used for the result badge and colour;
 * the actual money split is interpolated by SuggestionService.
 */
@Component
public class RiskScoringService {

    public static final int QUESTION_COUNT = 6;
    public static final int MIN_SCORE = 6;
    public static final int MAX_SCORE = 18;

    public ScoreResult score(int[] answers) {
        if (answers == null || answers.length != QUESTION_COUNT) {
            throw new IllegalArgumentException("Exactly " + QUESTION_COUNT + " answers are required");
        }
        RiskAnswer[] parsed = new RiskAnswer[QUESTION_COUNT];
        int total = 0;
        for (int i = 0; i < answers.length; i++) {
            int points = answers[i];
            if (points < 1 || points > 3) {
                throw new IllegalArgumentException("Each answer must be 1, 2 or 3");
            }
            parsed[i] = new RiskAnswer(i + 1, points);
            total += parsed[i].getPoints();
        }
        return new ScoreResult(total, bandFor(total));
    }

    public String bandFor(int score) {
        if (score < MIN_SCORE || score > MAX_SCORE) {
            throw new IllegalArgumentException("score must be between " + MIN_SCORE + " and " + MAX_SCORE);
        }
        if (score <= 10) {
            return "CONSERVATIVE";
        }
        if (score <= 14) {
            return "MODERATE";
        }
        return "AGGRESSIVE";
    }

    public record ScoreResult(int score, String profile) {
    }
}
