package com.example.melabor.model;

/**
 * Savings, fixed deposits and money market funds quote an annual rate, so the
 * estimate is simple one-year compounding at the low and high rate.
 */
public class RateBasedInvestment extends Investment {

    @Override
    public double[] estimateOneYear(double amount) {
        if (amount <= 0) {
            return new double[] {0.0, 0.0};
        }
        return new double[] {
            amount * (1.0 + getReturnLow() / 100.0),
            amount * (1.0 + getReturnHigh() / 100.0)
        };
    }

    @Override
    public String returnType() {
        return "RATE_BASED";
    }
}
