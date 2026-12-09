package com.example.melabor.exception;

/** Thrown when an API caller asks for an investment id that is not in the library. */
public class InvestmentNotFoundException extends RuntimeException {

    private final String investmentId;

    public InvestmentNotFoundException(String investmentId) {
        super("Investment not found: " + investmentId);
        this.investmentId = investmentId;
    }

    public String getInvestmentId() {
        return investmentId;
    }
}
