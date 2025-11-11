package ru.pulitko.weather.api;

import com.fasterxml.jackson.databind.JsonNode;
import ru.pulitko.weather.api.client.ApiClient;
import ru.pulitko.weather.api.exception.SdkException;
import ru.pulitko.weather.usecases.cache.WeatherCache;
import ru.pulitko.weather.usecases.strategy.WeatherUpdateStrategy;

/**
 * Core SDK interface that provides weather data to clients.
 * Caches data internally and delegates background refreshes to strategies.
 *
 * <p>Example usage:
 * <pre>
 * WeatherSdk sdk = WeatherSdkFactory.create("YOUR_API_KEY", Mode.ON_DEMAND);
 * JsonNode weather = sdk.getWeather("London");
 * </pre>
 * </p>
 *
 * @author Pavel Ulitko
 * @version 1.0.0
 */
public interface WeatherSdk {

    void setStrategy(WeatherUpdateStrategy strategy);
    void setApiClient(ApiClient apiClient);
    WeatherCache getCache();
    String getApiKey();
    WeatherUpdateStrategy getStrategy();
    JsonNode getWeather(String city) throws SdkException;
    void close();
}
