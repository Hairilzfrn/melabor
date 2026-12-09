package com.example.melabor.compare;

import com.example.melabor.library.InvestmentRepository;
import com.example.melabor.model.Investment;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Builds one label row per attribute where every value array lines up with the
 * requested investment ids. Rankable rows also carry the index of the single
 * better value so the frontend never has to guess what "better" means.
 */
@Component
public class ComparisonService {

    private static final int MAX_COMPARE = 3;

    private static final Pattern FIRST_NUMBER = Pattern.compile("\\d[\\d,]*\\.?\\d*");

    private final InvestmentRepository repository;

    public ComparisonService(InvestmentRepository repository) {
        this.repository = repository;
    }

    public ComparisonResult compare(String[] ids) {
        String[] requested = cleanIds(ids);
        if (requested.length < 2) {
            throw new IllegalArgumentException("Choose between 2 and 3 investments.");
        }
        if (requested.length > MAX_COMPARE) {
            throw new IllegalArgumentException("Choose between 2 and 3 investments.");
        }

        Investment[] chosen = new Investment[requested.length];
        String[] canonicalIds = new String[requested.length];
        String[] names = new String[requested.length];
        for (int i = 0; i < requested.length; i++) {
            chosen[i] = repository.findById(requested[i]);
            canonicalIds[i] = chosen[i].getId();
            names[i] = chosen[i].getName();
        }

        ComparisonRow[] rows = new ComparisonRow[11];
        rows[0] = row("Category", groupValues(chosen));
        rows[1] = row("Platform", platformValues(chosen));
        rows[2] = row("Shariah status", shariahValues(chosen));
        rows[3] = rankedRow("Started from", startValues(chosen), startNumbers(chosen), true);
        rows[4] = rankedRow("Expected returns", returnValues(chosen), returnNumbers(chosen), false);
        rows[5] = rankedRow("Risk level", riskValues(chosen), riskNumbers(chosen), true);
        rows[6] = row("Liquidity", liquidityValues(chosen));
        rows[7] = row("Who can join", whoValues(chosen));
        rows[8] = row("Eligibility", eligibilityValues(chosen));
        rows[9] = row("Entry range", rangeValues(chosen));
        rows[10] = row("Minimum entry options", minimumValues(chosen));

        return new ComparisonResult(canonicalIds, names, rows);
    }

    private String[] cleanIds(String[] ids) {
        if (ids == null || ids.length == 0) {
            return new String[0];
        }
        int valid = 0;
        for (int i = 0; i < ids.length; i++) {
            if (ids[i] != null && !ids[i].trim().isEmpty()) {
                valid++;
            }
        }
        String[] cleaned = new String[valid];
        int at = 0;
        for (int i = 0; i < ids.length; i++) {
            if (ids[i] != null && !ids[i].trim().isEmpty()) {
                cleaned[at++] = ids[i].trim();
            }
        }
        return cleaned;
    }

    private ComparisonRow row(String label, String[] values) {
        return new ComparisonRow(label, values, null);
    }

    private ComparisonRow rankedRow(String label, String[] values, double[] numbers, boolean lowerWins) {
        return new ComparisonRow(label, values, indexOfBest(numbers, lowerWins));
    }

    private Integer indexOfBest(double[] values, boolean lowerWins) {
        if (values == null || values.length == 0) {
            return null;
        }
        double best = values[0];
        int winners = 1;
        int winnerIndex = 0;
        for (int i = 1; i < values.length; i++) {
            boolean better = lowerWins ? values[i] < best : values[i] > best;
            boolean tie = values[i] == best;
            if (better) {
                best = values[i];
                winners = 1;
                winnerIndex = i;
            } else if (tie) {
                winners++;
            }
        }
        return winners == 1 ? winnerIndex : null;
    }

    private String[] groupValues(Investment[] chosen) {
        String[] values = new String[chosen.length];
        for (int i = 0; i < chosen.length; i++) {
            values[i] = chosen[i].getGroup();
        }
        return values;
    }

    private String[] platformValues(Investment[] chosen) {
        String[] values = new String[chosen.length];
        for (int i = 0; i < chosen.length; i++) {
            values[i] = chosen[i].getPlatform();
        }
        return values;
    }

    private String[] shariahValues(Investment[] chosen) {
        String[] values = new String[chosen.length];
        for (int i = 0; i < chosen.length; i++) {
            values[i] = chosen[i].getShariahStatus() + " (" + chosen[i].getShariahType() + ")";
        }
        return values;
    }

    private String[] startValues(Investment[] chosen) {
        String[] values = new String[chosen.length];
        for (int i = 0; i < chosen.length; i++) {
            values[i] = chosen[i].getStartFrom();
        }
        return values;
    }

    private double[] startNumbers(Investment[] chosen) {
        double[] values = new double[chosen.length];
        for (int i = 0; i < chosen.length; i++) {
            values[i] = firstNumber(chosen[i].getStartFrom());
        }
        return values;
    }

    private String[] returnValues(Investment[] chosen) {
        String[] values = new String[chosen.length];
        for (int i = 0; i < chosen.length; i++) {
            values[i] = join(chosen[i].getReturns(), " / ");
        }
        return values;
    }

    private double[] returnNumbers(Investment[] chosen) {
        double[] values = new double[chosen.length];
        for (int i = 0; i < chosen.length; i++) {
            values[i] = (chosen[i].getReturnLow() + chosen[i].getReturnHigh()) / 2.0;
        }
        return values;
    }

    private String[] riskValues(Investment[] chosen) {
        String[] values = new String[chosen.length];
        for (int i = 0; i < chosen.length; i++) {
            values[i] = riskLabel(chosen[i].getRiskMin(), chosen[i].getRiskMax())
                    + " (" + chosen[i].getRiskMin() + "-" + chosen[i].getRiskMax() + " / 5)";
        }
        return values;
    }

    private double[] riskNumbers(Investment[] chosen) {
        double[] values = new double[chosen.length];
        for (int i = 0; i < chosen.length; i++) {
            values[i] = (chosen[i].getRiskMin() + chosen[i].getRiskMax()) / 2.0;
        }
        return values;
    }

    private String[] liquidityValues(Investment[] chosen) {
        String[] values = new String[chosen.length];
        for (int i = 0; i < chosen.length; i++) {
            values[i] = chosen[i].getLiquidity();
        }
        return values;
    }

    private String[] whoValues(Investment[] chosen) {
        String[] values = new String[chosen.length];
        for (int i = 0; i < chosen.length; i++) {
            values[i] = chosen[i].getWhoCanJoin();
        }
        return values;
    }

    private String[] eligibilityValues(Investment[] chosen) {
        String[] values = new String[chosen.length];
        for (int i = 0; i < chosen.length; i++) {
            values[i] = join(chosen[i].getEligibility(), ", ");
        }
        return values;
    }

    private String[] rangeValues(Investment[] chosen) {
        String[] values = new String[chosen.length];
        for (int i = 0; i < chosen.length; i++) {
            values[i] = formatRm(chosen[i].getMinAmount()) + " - " + formatRm(chosen[i].getMaxAmount());
        }
        return values;
    }

    private String[] minimumValues(Investment[] chosen) {
        String[] values = new String[chosen.length];
        for (int i = 0; i < chosen.length; i++) {
            values[i] = join(chosen[i].getMinimumEntry(), ", ");
        }
        return values;
    }

    private double firstNumber(String text) {
        if (text == null) {
            return Double.MAX_VALUE;
        }
        Matcher matcher = FIRST_NUMBER.matcher(text);
        if (!matcher.find()) {
            return Double.MAX_VALUE;
        }
        try {
            return Double.parseDouble(matcher.group().replace(",", ""));
        } catch (NumberFormatException e) {
            return Double.MAX_VALUE;
        }
    }

    private String join(String[] parts, String separator) {
        if (parts == null || parts.length == 0) {
            return "-";
        }
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                text.append(separator);
            }
            text.append(parts[i]);
        }
        return text.toString();
    }

    private String riskLabel(int min, int max) {
        if (max <= 2) {
            return "Low";
        }
        if (min >= 5) {
            return "Very high";
        }
        if (min >= 4) {
            return "High";
        }
        return "Medium";
    }

    private String formatRm(double value) {
        return String.format(Locale.ROOT, "RM%,.0f", value);
    }
}
