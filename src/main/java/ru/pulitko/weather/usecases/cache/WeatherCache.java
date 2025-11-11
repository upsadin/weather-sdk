package ru.pulitko.weather.usecases.cache;


import com.fasterxml.jackson.databind.JsonNode;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

/**
 * Thread-safe in-memory cache for storing weather data.
 */
public class WeatherCache {
    private static final Logger log = LoggerFactory.getLogger(WeatherCache.class);

    private final Cache<String, JsonNode> cache;

    public WeatherCache(WeatherCacheConfig cacheConfig) {
        this.cache = Caffeine.newBuilder()
                .maximumSize(cacheConfig.maxSize())
                .expireAfterWrite(cacheConfig.ttl())
                .build();
    }

    /**
     * Returns cached weather JSON for a city if present and not expired.
     *
     * @param city city name
     * @return optional JSON node
     */
    public Optional<JsonNode> get(String city) {
        return Optional.ofNullable(cache.getIfPresent(city.toLowerCase()));
    }

    /**
     * Puts weather data into the cache for a city.
     *
     * @param city city name
     * @param data weather JSON
     */
    public void put(String city, JsonNode data) {
        cache.put(city.toLowerCase(), data);
        log.debug("City {} was cached", city);
    }

    /**
     * Returns a set of all currently cached city names.
     *
     * @return set of city names
     */
    public Set<String> getAllCachedCities() {
        return Set.copyOf(cache.asMap().keySet());
    }
}
