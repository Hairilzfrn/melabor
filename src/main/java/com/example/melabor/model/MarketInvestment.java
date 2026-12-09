package com.example.melabor.model;

/**
 * Market-linked products (gold, equity funds, ETFs, crypto) have no promised
 * return, so the API reports canEstimate=false instead of inventing a figure.
 * The ROI page can still project using the recorded range.
 */
public class MarketInvestment extends Investment {

    @Override
    public double[] estimateOneYear(double amount) {
        return new double[0];
    }

    @Override
    public String returnType() {
        return "MARKET";
    }
}
