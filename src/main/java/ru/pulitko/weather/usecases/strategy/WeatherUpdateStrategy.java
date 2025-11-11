package ru.pulitko.weather.usecases.strategy;

import ru.pulitko.weather.usecases.WeatherUpdateCallback;

/**
 * Defines strategy of refreshing weather data in the SDK.
 * <p>
 * On-demand mode updates weather only when a user asks.
 * Polling mode periodically refreshes all cached values
 * to provide zero-latency access.
 */
public interface WeatherUpdateStrategy {

    /**
     * Shutdown strategy resources if any.
     */
    default void shutdown() {
    }

    /**
     * Invoked on cache hit; triggers a callback to update a specific city.
     *
     * @param city city name that was a cache hit.
     */
    void onCacheHit(String city);

    /**
     * Initializes the strategy with a callback for SDK interaction.
     *
     * @param callback callback to trigger weather updates.
     */
    void init(WeatherUpdateCallback callback);
}
