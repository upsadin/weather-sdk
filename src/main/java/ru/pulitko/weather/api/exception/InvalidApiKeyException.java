package ru.pulitko.weather.api.exception;

/**
 * Thrown when the API key provided to the SDK is missing,
 * empty or rejected by the external weather service.
 * This indicates a configuration or authentication problem
 * and cannot be resolved by retrying the request.
 */
public class InvalidApiKeyException extends SdkException{
    public InvalidApiKeyException(String message) {
        super(message);
    }
}
