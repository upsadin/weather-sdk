package ru.pulitko.weather.api.exception;

/**
 * Thrown in case of I/O issues during an HTTP request —
 * including connection timeouts, DNS failures, or dropped packets.
 * This error *may* be temporary and is a candidate for automatic retries.
 */
public class NetworkException extends SdkException{
    public NetworkException(String message) {
        super(message);
    }

    public NetworkException(String message, Throwable cause) {
        super(message, cause);
    }
}
