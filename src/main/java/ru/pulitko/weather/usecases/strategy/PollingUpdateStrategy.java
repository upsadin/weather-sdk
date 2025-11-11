package ru.pulitko.weather.usecases.strategy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.pulitko.weather.usecases.WeatherUpdateCallback;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Strategy for automatically polling all cached cities at fixed intervals.
 */
public class PollingUpdateStrategy implements WeatherUpdateStrategy {
    private static final Logger log = LoggerFactory.getLogger(PollingUpdateStrategy.class);
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
    private WeatherUpdateCallback callback;

    private static final int UPDATE_DELAY = 9;

    /**
     * Initializes the strategy with a callback and starts background polling.
     *
     * @param callback callback to trigger weather updates.
     */
    @Override
    public void init(WeatherUpdateCallback callback) {
        this.callback = callback;
        log.info("OnDemand update strategy initialized");
        startPolling();
    }

    /**
     * starts background automatically polling all cached cities at fixed intervals
     */
    private void startPolling() {
        executor.scheduleWithFixedDelay(() -> {
                    try {
                        callback.updateWeatherForAllCachedCity();
                    } catch (Exception e) {
                        log.error("Polling update failed", e);
                    }
                },
                0,
                UPDATE_DELAY,
                TimeUnit.MINUTES);
        log.info("Polling started, interval={} minutes", UPDATE_DELAY);
    }

    /**
     * No action on cache hit for polling strategy.
     *
     * @param city city name that was a cache hit.
     */
    @Override
    public void onCacheHit(String city) {
    }

    /**
     * Shuts down background executor for polling.
     */
    @Override
    public void shutdown() {
        executor.shutdownNow();
    }
}
