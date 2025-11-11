package ru.pulitko.weather.api.exception;

/**
 * Thrown when an SDK method receives an argument that
 * does not meet validation requirements. Example:
 *  - city name is null or blank
 *  - unsupported mode passed to the factory
 * Indicates incorrect usage of the SDK.
 */
public class InvalidArgumentException  extends SdkException{
    public InvalidArgumentException(String message) {
        super(message);
    }
}
