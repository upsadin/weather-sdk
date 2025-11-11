package ru.pulitko.weather.usecases.strategy;

import org.junit.jupiter.api.Test;
import ru.pulitko.weather.usecases.WeatherUpdateCallback;
import static org.mockito.Mockito.*;

class PollingUpdateStrategyTest {

    @Test
    void testRefreshCacheCallsCallback() {
        WeatherUpdateCallback mockCallback = mock(WeatherUpdateCallback.class);
        PollingUpdateStrategy strategy = new PollingUpdateStrategy();
        strategy.init(mockCallback);
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        verify(mockCallback, times(1)).updateWeatherForAllCachedCity();
        strategy.shutdown();
    }
}