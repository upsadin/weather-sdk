package ru.pulitko.weather.usecases;

/**
 * Callback interface used by strategies to request weather updates from SDK.
 */
public interface WeatherUpdateCallback {
    /**
     * Update weather information for a specific city.
     *
     * @param city city name to update.
     */
    void updateWeatherForCity(String city);
    /**
     * Update weather information for all cached cities.
     */
    void updateWeatherForAllCachedCity();
}
