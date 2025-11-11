package ru.pulitko.weather.api.exception;

/**
 * Thrown when the external weather API responds with a valid HTTP response
 * but indicates a failure through status code or error payload.
 * Example: quota exceeded, invalid request parameters, server error.
 * Retrying usually does not help unless the underlying cause changes.
 */
public class ApiErrorException extends SdkException{
    public ApiErrorException(String message) {
        super(message);
    }

    public ApiErrorException(String message, Throwable cause) {
        super(message, cause);
    }
}
