package com.example.melabor.roi;

import com.example.melabor.model.Investment;
import org.springframework.stereotype.Component;

/**
 * Monthly compound projection with a recurring contribution. Three series are
 * produced from the low rate, the midpoint and the high rate so the graph shows
 * a range instead of a single promise.
 */
@Component
public class RoiCalculator {

    private static final int CALENDAR_MONTHS = 12;
    private static final double MAX_CONTRIBUTION = 10_000_000;

    public RoiProjection project(Investment investment, double monthlyContribution, int months) {
        if (!Double.isFinite(monthlyContribution) || monthlyContribution < 0) {
            throw new IllegalArgumentException("monthly must be zero or greater");
        }
        if (monthlyContribution > MAX_CONTRIBUTION) {
            throw new IllegalArgumentException("monthly is too large");
        }
        double[] plan = new double[CALENDAR_MONTHS];
        for (int i = 0; i < CALENDAR_MONTHS; i++) {
            plan[i] = monthlyContribution;
        }
        return project(investment, plan, months);
    }

    /**
     * Projects growth using a twelve-month contribution plan. The plan repeats
     * cyclically for horizons longer than a year (January again at month 13).
     */
    public RoiProjection project(Investment investment, double[] contributions, int months) {
        if (contributions == null || contributions.length != CALENDAR_MONTHS) {
            throw new IllegalArgumentException(
                    "contributions must contain exactly " + CALENDAR_MONTHS + " values");
        }
        for (int i = 0; i < contributions.length; i++) {
            double value = contributions[i];
            if (!Double.isFinite(value) || value < 0) {
                throw new IllegalArgumentException("each contribution must be zero or greater");
            }
            if (value > MAX_CONTRIBUTION) {
                throw new IllegalArgumentException("a contribution is too large");
            }
        }
        if (months < 1 || months > 600) {
            throw new IllegalArgumentException("months must be between 1 and 600");
        }

        double lowRate = investment.getReturnLow() / 100.0 / 12.0;
        double highRate = investment.getReturnHigh() / 100.0 / 12.0;
        double averageRate = (lowRate + highRate) / 2.0;

        double[] invested = new double[months + 1];
        double[] conservative = new double[months + 1];
        double[] average = new double[months + 1];
        double[] best = new double[months + 1];

        double conservativeBalance = 0;
        double averageBalance = 0;
        double bestBalance = 0;
        double paidIn = 0;

        for (int month = 1; month <= months; month++) {
            double contribution = contributions[(month - 1) % CALENDAR_MONTHS];
            paidIn += contribution;
            conservativeBalance = conservativeBalance * (1.0 + lowRate) + contribution;
            averageBalance = averageBalance * (1.0 + averageRate) + contribution;
            bestBalance = bestBalance * (1.0 + highRate) + contribution;

            invested[month] = round2(paidIn);
            conservative[month] = round2(conservativeBalance);
            average[month] = round2(averageBalance);
            best[month] = round2(bestBalance);
        }

        return new RoiProjection(
                investment.getId(),
                investment.getName(),
                months,
                investment.getReturnLow(),
                investment.getReturnHigh(),
                invested,
                conservative,
                average,
                best);
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
