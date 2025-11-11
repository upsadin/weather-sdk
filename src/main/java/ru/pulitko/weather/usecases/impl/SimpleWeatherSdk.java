package ru.pulitko.weather.usecases.impl;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.pulitko.weather.api.WeatherSdk;
import ru.pulitko.weather.api.client.ApiClient;
import ru.pulitko.weather.api.exception.SdkException;
import ru.pulitko.weather.usecases.mapper.WeatherJsonMapper;
import ru.pulitko.weather.usecases.WeatherUpdateCallback;
import ru.pulitko.weather.usecases.cache.WeatherCache;
import ru.pulitko.weather.usecases.cache.WeatherCacheConfig;
import ru.pulitko.weather.usecases.strategy.WeatherUpdateStrategy;

import java.util.Optional;
import java.util.Set;

/**
 * Core SDK class that provides weather data to clients.
 * Caches data internally and delegates background refreshes to strategies.
 */
public class SimpleWeatherSdk implements WeatherSdk, WeatherUpdateCallback, AutoCloseable {
    Logger log = LoggerFactory.getLogger(SimpleWeatherSdk.class);
    private final String apiKey;
    private WeatherUpdateStrategy strategy;
    private ApiClient apiClient;
    private final WeatherCache cache = new WeatherCache(WeatherCacheConfig.defaults());

    public SimpleWeatherSdk(String apiKey, ApiClient apiClient) {
        this.apiKey = apiKey;
        this.apiClient = apiClient;
    }

    /**
     * Sets the strategy for this SDK.
     *
     * @param strategy WeatherUpdateStrategy instance.
     */
    @Override
    public void setStrategy(WeatherUpdateStrategy strategy) {
        if (this.strategy != null) {
            this.strategy.shutdown();
        }
        this.strategy = strategy;
        this.strategy.init(this);
    }

    /**
     * Sets the Api Client for this SDK.
     *
     * @param apiClient Api Client instance.
     */
    @Override
    public void setApiClient(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    /**
     * Returns the internal weather cache.
     *
     * @return WeatherCache instance.
     */
    @Override
    public WeatherCache getCache() {
        return cache;
    }

    /**
     * Returns the API key associated with this SDK instance
     *
     * @return the Api key as String
     */
    @Override
    public String getApiKey() {
        return apiKey;
    }

    /**
     * Returns the WeatherUpdateStrategy instance associated with this SDK instance
     *
     * @return the WeatherUpdateStrategy instance
     */
    @Override
    public WeatherUpdateStrategy getStrategy() {
        return strategy;
    }

    /**
     * Returns weather information for a city, using cache if available and valid.
     *
     * @param city city name to query.
     * @return weather JSON for the city.
     * @throws SdkException in case of errors (network, city not found, API errors).
     */
    @Override
    public JsonNode getWeather(String city) throws SdkException {
        Optional<JsonNode> cached = cache.get(city);
        if (cached.isPresent()) {
            strategy.onCacheHit(city);
            return cached.get();
        }

        log.info("Cache miss for city {}", city);
        return fetchFromApiAndCache(city);
    }

    /**
     * Updates weather information for a specific city by fetching from API.
     *
     * @param city city name to update.
     */
    @Override
    public void updateWeatherForCity(String city) {
        fetchFromApiAndCache(city);
    }

    /**
     * Updates weather information for all cities stored in cache.
     */
    @Override
    public void updateWeatherForAllCachedCity() {
        Set<String> allCachedCities = cache.getAllCachedCities();
        for (String city : allCachedCities) {
            fetchFromApiAndCache(city);
        }
        log.info("All cache was updated");
    }

    /**
     * Fetches weather information for the given city from the remote API and stores
     * the result in the internal cache. This method bypasses cache validation and always
     * performs a fresh network request through the configured {@link ApiClient}.
     * <p>
     * The method is used internally by the SDK for both cache miss handling and
     * background updates triggered by strategies such as polling.
     *
     * @param city the city name for which weather data should be updated and cached;
     *             must not be {@code null} or empty
     * @return the latest weather data returned by the API as {@link JsonNode}
     * @throws SdkException if a networking failure happens, response format is invalid,
     *                      or the city cannot be resolved via the API
     * @see #getWeather(String)
     * @see WeatherUpdateStrategy
     * @see ApiClient
     */
    private JsonNode fetchFromApiAndCache(String city) {
        JsonNode rawCityData = apiClient.getWeather(city, getApiKey());
        JsonNode resultCityData = WeatherJsonMapper.map(rawCityData);
        cache.put(city, resultCityData);
        log.info("Data hit and cached for city {}", city);
        return resultCityData;
    }

    /**
     * Closes SDK resources including strategy and HTTP client.
     * Should be called only via {@link ru.pulitko.weather.usecases.factory.WeatherSdkFactory#destroy}.
     */
    @Override
    public void close() {
        if (strategy != null) {
            this.strategy.shutdown();
        }
        if (apiClient != null) {
            this.apiClient.close();
        }
        log.info("SDK closed for ApiKey {}", mask(apiKey));
    }

    /**
     * Masks an API key for logging purposes, showing only last half of characters.
     *
     * @param key API key to mask
     * @return masked API key string
     */
    private static String mask(String key) {
        return "****" + key.substring(key.length() / 2);
    }

}
