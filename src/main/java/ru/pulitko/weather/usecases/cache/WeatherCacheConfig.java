package ru.pulitko.weather.usecases.cache;

import java.time.Duration;

/**
 * Caffeine cache configuration used by WeatherCache,
 * defines TTL and maximum number of stored cities.
 */
public record WeatherCacheConfig(int maxSize, Duration ttl) {

    public static WeatherCacheConfig defaults() {
        return new WeatherCacheConfig(10, Duration.ofMinutes(10));
    }


}
