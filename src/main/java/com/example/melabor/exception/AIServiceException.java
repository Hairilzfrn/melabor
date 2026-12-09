package com.example.melabor.exception;

/**
 * The mandatory AI failure exception. AIHelper throws it for a missing key,
 * a network error or an unreadable reply so the caller can show a clear
 * fallback message instead of pretending an answer came from the model.
 */
public class AIServiceException extends RuntimeException {

    public AIServiceException(String message) {
        super(message);
    }

    public AIServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
