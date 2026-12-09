package com.example.melabor.exception;

/** Thrown when a row in a plain-text data file cannot be parsed. */
public class InvestmentDataException extends RuntimeException {

    public InvestmentDataException(String message) {
        super(message);
    }

    public InvestmentDataException(String message, Throwable cause) {
        super(message, cause);
    }
}
