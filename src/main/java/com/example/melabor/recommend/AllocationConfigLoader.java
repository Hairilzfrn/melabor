package com.example.melabor.recommend;

import com.example.melabor.data.DataInitializer;
import com.example.melabor.exception.InvestmentDataException;
import com.example.melabor.model.AllocationRule;
import jakarta.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Loads data/allocation-config.txt into an AllocationRule[] (arrays only). */
@Component
public class AllocationConfigLoader {

    private final DataInitializer data;
    private AllocationRule[] rules = new AllocationRule[8];
    private int count = 0;

    public AllocationConfigLoader(DataInitializer data) {
        this.data = data;
    }

    @PostConstruct
    public void load() {
        Path file = data.path("allocation-config.txt");
        try (BufferedReader reader = Files.newBufferedReader(file)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                try {
                    add(parse(trimmed));
                } catch (InvestmentDataException e) {
                    throw new InvestmentDataException(
                            "Invalid allocation-config.txt line " + lineNumber + ": " + e.getMessage(), e);
                }
            }
        } catch (IOException e) {
            throw new InvestmentDataException("Unable to read " + file, e);
        }
        if (count == 0) {
            throw new InvestmentDataException("allocation-config.txt has no rules");
        }
    }

    public AllocationRule[] all() {
        AllocationRule[] copy = new AllocationRule[count];
        System.arraycopy(rules, 0, copy, 0, count);
        return copy;
    }

    public AllocationRule ruleFor(String profile) {
        for (int i = 0; i < count; i++) {
            if (rules[i].getProfile().equalsIgnoreCase(profile)) {
                return rules[i];
            }
        }
        throw new InvestmentDataException("No allocation rule for profile " + profile);
    }

    private void add(AllocationRule rule) {
        if (count == rules.length) {
            AllocationRule[] grown = new AllocationRule[rules.length * 2];
            System.arraycopy(rules, 0, grown, 0, count);
            rules = grown;
        }
        rules[count++] = rule;
    }

    private AllocationRule parse(String line) {
        String[] parts = line.split("\\|", -1);
        if (parts.length != 7) {
            throw new InvestmentDataException("expected 7 columns but found " + parts.length);
        }
        AllocationRule rule = new AllocationRule();
        rule.setProfile(parts[0].trim().toUpperCase(Locale.ROOT));
        rule.setMinScore(integer(parts[1], "minScore"));
        rule.setMaxScore(integer(parts[2], "maxScore"));
        rule.setRiskFreePct(integer(parts[3], "riskFreePct"));
        rule.setAsbPct(integer(parts[4], "asbPct"));
        rule.setTabungHajiPct(integer(parts[5], "tabungHajiPct"));
        rule.setGoldPct(integer(parts[6], "goldPct"));

        if (rule.getMinScore() > rule.getMaxScore()) {
            throw new InvestmentDataException("minScore is above maxScore for " + rule.getProfile());
        }
        int total = rule.getRiskFreePct() + rule.getAsbPct()
                + rule.getTabungHajiPct() + rule.getGoldPct();
        if (total != 100) {
            throw new InvestmentDataException("percentages must add up to 100 for " + rule.getProfile());
        }
        if (rule.getRiskFreePct() < 0 || rule.getAsbPct() < 0
                || rule.getTabungHajiPct() < 0 || rule.getGoldPct() < 0) {
            throw new InvestmentDataException("percentages cannot be negative for " + rule.getProfile());
        }
        return rule;
    }

    private int integer(String raw, String field) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new InvestmentDataException("invalid " + field + " value '" + raw + "'", e);
        }
    }
}
