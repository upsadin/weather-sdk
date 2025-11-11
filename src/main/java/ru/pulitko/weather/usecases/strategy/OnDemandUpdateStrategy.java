package ru.pulitko.weather.usecases.strategy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.pulitko.weather.api.exception.SdkException;
import ru.pulitko.weather.usecases.WeatherUpdateCallback;

import java.util.concurrent.CompletableFuture;

/**
 * Strategy for updating weather information only on-demand.
 */
public class OnDemandUpdateStrategy implements WeatherUpdateStrategy {
    private static final Logger log = LoggerFactory.getLogger(OnDemandUpdateStrategy.class);
    private WeatherUpdateCallback callback;

    /**
     * Initializes the strategy with a callback for SDK interaction.
     *
     * @param callback callback to trigger weather updates.
     */
    @Override
    public void init(WeatherUpdateCallback callback) {

        this.callback = callback;
        log.info("OnDemand update strategy initialized");
    }

    /**
     * Invoked on cache hit; triggers a callback to update a specific city.
     *
     * @param city city name that was a cache hit.
     */
    @Override
    public void onCacheHit(String city) {
        log.debug("Refreshing weather for city {}", city);
        CompletableFuture.runAsync(() -> {
            try {
                callback.updateWeatherForCity(city);
            } catch (Exception e) {
                log.warn("[{}] Failed to async refresh weather for {}", e, city);
                throw new SdkException("Failed to async refresh weather for " + city);
            }
        });

    }

    /**
     * Shutdown strategy resources if any (noop for on-demand).
     */
    @Override
    public void shutdown() {
    }

}
