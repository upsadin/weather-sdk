package ru.pulitko.weather.api.exception;

/**
 * Thrown when the external weather API returns malformed JSON
 * or a response that does not match the expected structure.
 * Indicates either API contract change or a backend issue
 * and may require SDK update or fallback logic.
 */
public class InvalidResponseException extends SdkException{
    public InvalidResponseException(String message) {
        super(message);
    }

    public InvalidResponseException(String message, Throwable cause) {
        super(message, cause);
    }
}
