package com.example.melabor.model;

/**
 * Fixed-price unit trusts (ASB and ASM) have a locked RM1.00 unit price, so the
 * amount buys units at RM1.00 and the units grow by the declared dividend.
 */

public class FixedUnitInvestment extends Investment {

    private static final double UNIT_PRICE = 1.00;

    @Override
    public double[] estimateOneYear(double amount) {
        if (amount <= 0) {
            return new double[] {0.0, 0.0};
        }
        double units = Math.floor(amount / UNIT_PRICE);
        double invested = units * UNIT_PRICE;
        return new double[] {
            invested * (1.0 + getReturnLow() / 100.0),
            invested * (1.0 + getReturnHigh() / 100.0)
        };
    }

    @Override
    public String returnType() {
        return "FIXED_UNIT";
    }
}
