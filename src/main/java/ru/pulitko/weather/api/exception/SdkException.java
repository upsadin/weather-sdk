package ru.pulitko.weather.api.exception;

/**
 * Base exception type for all SDK-related failures.
 * Wraps both network and logical errors, providing a unified
 * error handling model for SDK consumers.
 */
public class SdkException extends RuntimeException{
    public SdkException(String message) {
        super(message);
    }

    public SdkException(String message, Throwable cause) {
        super(message, cause);
    }
}
