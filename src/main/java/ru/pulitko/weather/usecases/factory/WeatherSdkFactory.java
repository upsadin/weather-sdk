package ru.pulitko.weather.usecases.factory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.pulitko.weather.api.Mode;
import ru.pulitko.weather.api.client.ApiClient;
import ru.pulitko.weather.api.client.HttpApiClient;
import ru.pulitko.weather.api.exception.InvalidApiKeyException;
import ru.pulitko.weather.api.exception.InvalidArgumentException;
import ru.pulitko.weather.api.exception.SdkException;
import ru.pulitko.weather.api.WeatherSdk;
import ru.pulitko.weather.usecases.impl.SimpleWeatherSdk;
import ru.pulitko.weather.usecases.strategy.OnDemandUpdateStrategy;
import ru.pulitko.weather.usecases.strategy.PollingUpdateStrategy;
import ru.pulitko.weather.usecases.strategy.WeatherUpdateStrategy;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Factory class for creating and managing WeatherSdk instances.
 * Ensures one SDK instance per API key and provides lifecycle management.
 *
 * @author Pavel Ulitko
 *  * @version 1.0.0
 */
public class WeatherSdkFactory {
    private static final Map<String, WeatherSdk> sdkInstances = new HashMap<>();
    private static final Map<Mode, Supplier<WeatherUpdateStrategy>> strategyRegistry = new HashMap<>();
    private static final Logger log = LoggerFactory.getLogger(WeatherSdkFactory.class);

    static {
        for (Mode mode : Mode.values()) {
            strategyRegistry.put(mode, getSupplierForMode(mode));
        }
    }

    /**
     * Generates Supplier objects from current modes to create an appropriate strategy for the SDK object
     * @param mode the strategy mode
     * @return Supplier in order to get WeatherUpdateStrategy
     */
    private static Supplier<WeatherUpdateStrategy> getSupplierForMode(Mode mode) {
        switch (mode) {
            case ON_DEMAND: return OnDemandUpdateStrategy::new;
            case POLLING: return PollingUpdateStrategy::new;
            default: return OnDemandUpdateStrategy::new;
        }
    }
    /**
     * Creates or returns an existing WeatherSdk instance for a given API key and mode.
     * If an instance for the same key already exists, the strategy must be the same as in the request.
     *
     * @param apiKey the API key to use with the OpenWeather API.
     * @param mode the strategy mode (ON_DEMAND or POLLING at that moment).
     * @return WeatherSdk instance associated with the key.
     * @throws SdkException if key is null/empty or mode is null/unregistered.
     */
    public static synchronized WeatherSdk create(String apiKey, Mode mode) throws SdkException {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("API key is null or empty");
            throw new InvalidApiKeyException("API key must not be null or empty");
        }
        if (mode == null) {
            log.warn("Mode is null");
            throw new InvalidArgumentException("Mode must not be null");
        }
        Supplier<WeatherUpdateStrategy> strategySupplier = strategyRegistry.get(mode);
        if (strategySupplier == null) {
            log.warn("Mode is unregistered");
            throw new InvalidArgumentException("No strategy registered for mode: "
                    + mode + ". Available modes: " + Arrays.toString(Mode.values()));
        }
        WeatherUpdateStrategy strategy = strategySupplier.get();

        if (sdkInstances.containsKey(apiKey)) {
            WeatherSdk existingSdk = sdkInstances.get(apiKey);
            if (!existingSdk.getStrategy().getClass().equals(strategy.getClass())) {
                log.warn("Attempt to change update mode for already created SDK");
                throw new InvalidArgumentException(
                        "SDK for this API key already created with different mode. " +
                                "Use WeatherSdkFactory.destroy() first or create with same mode."
                );
            }
            log.info("SDK already created for key={}, reusing instance", mask(apiKey));
            return existingSdk;
        }

        ApiClient apiClient = new HttpApiClient();
        WeatherSdk weatherSdk = new SimpleWeatherSdk(apiKey, apiClient);
        weatherSdk.setStrategy(strategy);
        sdkInstances.put(apiKey, weatherSdk);
        log.info("Created WeatherSdk with mode={}", mode);
        return weatherSdk;
    }

    /**
     * Destroys a WeatherSdk instance, shutting down its strategy and client,
     * and removes it from the internal registry.
     *
     * @param sdk the WeatherSdk instance to destroy.
     */
    public static synchronized void destroy(WeatherSdk sdk) {
        if (!sdkInstances.containsKey(sdk.getApiKey())) {
            log.warn("Sdk is invalid");
            throw new InvalidArgumentException("Sdk is invalid");

        }
        String key = sdk.getApiKey();
        sdkInstances.remove(key);
        sdk.close();
        log.info("SDK destroyed for key {}", mask(key));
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
