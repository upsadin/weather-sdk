package ru.pulitko.weather.api.client;

import com.fasterxml.jackson.databind.JsonNode;
import ru.pulitko.weather.api.exception.SdkException;

/**
 * Low-level HTTP client abstraction used by the SDK to interact with
 * external weather data providers. Implementations are responsible for
 * performing network requests and JSON parsing.
 * Allows swapping the HTTP provider without modifying the SDK core.
 */
public interface ApiClient {
    /**
     * Fetches weather for a given city using the provided API key.
     * Performs geo lookup, then retrieves weather data.
     *
     * @param city city name
     * @param apiKey API key to use
     * @return weather JSON normalized by SDK
     * @throws SdkException for network errors, parsing errors, or API errors.
     */
    JsonNode getWeather(String city, String apiKey);

    /**
     * Close client resources if any.
     * HttpClient in JDK 11 does not require explicit closure.
     */
    void close();
}
