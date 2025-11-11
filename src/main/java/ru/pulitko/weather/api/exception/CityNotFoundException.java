package ru.pulitko.weather.api.exception;

/**
 * Thrown when the city requested by the user does not exist in the
 * external weather service database, or no coordinates can be resolved.
 * This is not a transient error — retrying the same city name will not fix it.
 */
public class CityNotFoundException extends SdkException{
    public CityNotFoundException(String message) {
        super(message);
    }
}
