package com.qualiged.conversion.exception;

/**
 * Failure while running the external conversion engine (LibreOffice).
 */
public class ConversionEngineException extends RuntimeException {

    public ConversionEngineException(String message) {
        super(message);
    }

    public ConversionEngineException(String message, Throwable cause) {
        super(message, cause);
    }
}
