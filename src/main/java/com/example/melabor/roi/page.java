package com.example.melabor.roi;

import com.example.melabor.library.InvestmentRepository;
import com.example.melabor.model.Investment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Feature 2 REST surface: projected growth for one investment. */
@RestController("roiPage")
@RequestMapping("/api")
public class page {

    private static final int CALENDAR_MONTHS = 12;

    private final InvestmentRepository repository;
    private final RoiCalculator calculator;

    public page(InvestmentRepository repository, RoiCalculator calculator) {
        this.repository = repository;
        this.calculator = calculator;
    }

    @GetMapping("/roi")
    public RoiProjection roi(
            @RequestParam String id,
            @RequestParam(defaultValue = "0") double monthly,
            @RequestParam(required = false) String contributions,
            @RequestParam(defaultValue = "12") int months) {
        Investment investment = repository.findById(id);
        if (contributions != null && !contributions.isBlank()) {
            return calculator.project(investment, parseContributions(contributions), months);
        }
        return calculator.project(investment, monthly, months);
    }

    private double[] parseContributions(String raw) {
        String[] parts = raw.split(",", -1);
        if (parts.length != CALENDAR_MONTHS) {
            throw new IllegalArgumentException(
                    "contributions must contain exactly " + CALENDAR_MONTHS + " comma-separated values");
        }
        double[] values = new double[CALENDAR_MONTHS];
        for (int i = 0; i < parts.length; i++) {
            String value = parts[i].trim();
            if (value.isEmpty()) {
                values[i] = 0;
                continue;
            }
            try {
                values[i] = Double.parseDouble(value);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("contributions must be numbers", e);
            }
        }
        return values;
    }
}
