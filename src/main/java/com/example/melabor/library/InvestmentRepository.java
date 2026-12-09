package com.example.melabor.library;

import com.example.melabor.data.DataInitializer;
import com.example.melabor.exception.InvestmentDataException;
import com.example.melabor.exception.InvestmentNotFoundException;
import com.example.melabor.model.FixedUnitInvestment;
import com.example.melabor.model.Investment;
import com.example.melabor.model.MarketInvestment;
import com.example.melabor.model.RateBasedInvestment;
import jakarta.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.springframework.stereotype.Repository;

/**
 * Loads data/investments.txt once at startup. The guideline forbids Java
 * Collections, so rows live in a growable Investment[] plus a count and every
 * lookup is a plain indexed loop.
 */
@Repository
public class InvestmentRepository {

    private final DataInitializer data;
    private Investment[] investments = new Investment[16];
    private int count = 0;

    public InvestmentRepository(DataInitializer data) {
        this.data = data;
    }

    @PostConstruct
    public void load() {
        Path file = data.path("investments.txt");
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
                    add(parseRow(trimmed));
                } catch (InvestmentDataException e) {
                    System.err.println("Skipping investments.txt line " + lineNumber + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new InvestmentDataException("Unable to read " + file, e);
        }
    }

    public int count() {
        return count;
    }

    public Investment[] findAll() {
        Investment[] copy = new Investment[count];
        System.arraycopy(investments, 0, copy, 0, count);
        return copy;
    }

    public Investment findById(String id) {
        if (id != null) {
            for (int i = 0; i < count; i++) {
                if (investments[i].getId().equalsIgnoreCase(id)) {
                    return investments[i];
                }
            }
        }
        throw new InvestmentNotFoundException(id == null ? "" : id);
    }

    public Investment[] filter(String filter) {
        if (filter == null || filter.isBlank() || filter.equalsIgnoreCase("all")) {
            return findAll();
        }
        String value = filter.trim().toLowerCase(Locale.ROOT);
        int matches = 0;
        for (int i = 0; i < count; i++) {
            if (matches(investments[i], value)) {
                matches++;
            }
        }
        Investment[] result = new Investment[matches];
        int at = 0;
        for (int i = 0; i < count; i++) {
            if (matches(investments[i], value)) {
                result[at++] = investments[i];
            }
        }
        return result;
    }

    private boolean matches(Investment investment, String value) {
        if (value.equals("shariah")) {
            return "Shariah".equalsIgnoreCase(investment.getShariahStatus());
        }
        if (value.equals("low-risk")) {
            return investment.getRiskMax() <= 2;
        }
        if (value.equals("high-risk")) {
            return investment.getRiskMin() >= 4;
        }
        return investment.getGroup() != null
                && investment.getGroup().toLowerCase(Locale.ROOT).contains(value);
    }

    private void add(Investment investment) {
        if (count == investments.length) {
            Investment[] grown = new Investment[investments.length * 2];
            System.arraycopy(investments, 0, grown, 0, count);
            investments = grown;
        }
        investments[count++] = investment;
    }

    private Investment parseRow(String line) {
        String[] parts = line.split("\\|", -1);
        if (parts.length != 20) {
            throw new InvestmentDataException("expected 20 columns but found " + parts.length);
        }
        Investment investment = createType(clean(parts[1]));
        investment.setId(clean(parts[0]));
        if (investment.getId().isEmpty()) {
            throw new InvestmentDataException("id is empty");
        }
        investment.setName(clean(parts[2]));
        investment.setGroup(clean(parts[3]));
        investment.setPlatform(clean(parts[4]));
        investment.setShariahType(clean(parts[5]));
        investment.setShariahStatus(clean(parts[6]));
        investment.setStartFrom(clean(parts[7]));
        investment.setMinimumEntry(list(parts[8]));
        investment.setReturns(list(parts[9]));
        investment.setReturnLow(number(parts[10], "returnLow"));
        investment.setReturnHigh(number(parts[11], "returnHigh"));
        investment.setRiskMin(integer(parts[12], "riskMin"));
        investment.setRiskMax(integer(parts[13], "riskMax"));
        investment.setRiskSummary(clean(parts[14]));
        investment.setLiquidity(clean(parts[15]));
        investment.setWhoCanJoin(clean(parts[16]));
        investment.setEligibility(list(parts[17]));
        investment.setMinAmount(number(parts[18], "minAmount"));
        investment.setMaxAmount(number(parts[19], "maxAmount"));
        validate(investment);
        return investment;
    }

    private Investment createType(String type) {
        if ("FIXED_UNIT".equals(type)) {
            return new FixedUnitInvestment();
        }
        if ("RATE_BASED".equals(type)) {
            return new RateBasedInvestment();
        }
        if ("MARKET".equals(type)) {
            return new MarketInvestment();
        }
        throw new InvestmentDataException("unknown type '" + type + "'");
    }

    private void validate(Investment investment) {
        if (investment.getRiskMin() < 1 || investment.getRiskMax() > 5
                || investment.getRiskMin() > investment.getRiskMax()) {
            throw new InvestmentDataException("risk range must be inside 1-5 for " + investment.getId());
        }
        if (investment.getMaxAmount() < investment.getMinAmount()) {
            throw new InvestmentDataException("maxAmount is below minAmount for " + investment.getId());
        }
    }

    private String clean(String raw) {
        return raw == null ? "" : raw.trim();
    }

    private double number(String raw, String field) {
        try {
            return Double.parseDouble(clean(raw));
        } catch (NumberFormatException e) {
            throw new InvestmentDataException("invalid " + field + " value '" + raw + "'", e);
        }
    }

    private int integer(String raw, String field) {
        try {
            return Integer.parseInt(clean(raw));
        } catch (NumberFormatException e) {
            throw new InvestmentDataException("invalid " + field + " value '" + raw + "'", e);
        }
    }

    private String[] list(String raw) {
        if (raw == null || raw.isBlank()) {
            return new String[0];
        }
        String[] parts = raw.split(";", -1);
        int size = 0;
        for (int i = 0; i < parts.length; i++) {
            if (!parts[i].isBlank()) {
                size++;
            }
        }
        String[] values = new String[size];
        int at = 0;
        for (int i = 0; i < parts.length; i++) {
            if (!parts[i].isBlank()) {
                values[at++] = parts[i].trim();
            }
        }
        return values;
    }
}
