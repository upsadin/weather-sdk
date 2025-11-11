package ru.pulitko.weather.usecases.strategy;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.pulitko.weather.api.client.ApiClient;
import ru.pulitko.weather.api.exception.SdkException;
import ru.pulitko.weather.usecases.WeatherUpdateCallback;
import ru.pulitko.weather.usecases.impl.SimpleWeatherSdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OnDemandUpdateStrategyTest {
    private static final String CITY = "berlin";
    @Mock
    ApiClient apiClient;

    @Mock
    WeatherUpdateCallback mockCallback;

    @Test
    void testOnCacheHitCallsCallback() {
        OnDemandUpdateStrategy strategy = new OnDemandUpdateStrategy();
        strategy.init(mockCallback);
        strategy.onCacheHit("Berlin");
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        verify(mockCallback, times(1)).updateWeatherForCity("Berlin");
    }

    @Test
    void getWeatherReturnsCachedImmediatelyAndUpdatesAsync() throws SdkException {

        SimpleWeatherSdk sdk = new SimpleWeatherSdk("test", apiClient);
        sdk.setStrategy(new OnDemandUpdateStrategy());
        ObjectMapper om = new ObjectMapper();
        String raw = """
            {
                "weather":[{"main":"Clouds","description":"scattered clouds"}],
                "main":{"temp":269.6,"feels_like":267.57},
                "visibility":10000,
                "wind":{"speed":1.38},
                "dt":1675744800,
                "sys":{"sunrise":1675751262,"sunset":1675787560},
                "timezone":3600,
                "name":"Zocca"
            }
        """;

        JsonNode initialData = null;
        try {
            initialData = om.readTree(raw);
        } catch (JsonProcessingException e) {
            fail(e);
        }

        when(apiClient.getWeather(eq(CITY), anyString())).thenReturn(initialData);
        sdk.updateWeatherForCity(CITY);
        JsonNode cached = sdk.getWeather(CITY);
        assertEquals(269.6, cached.get("temperature").get("temp").asDouble());
        verify(apiClient, atLeastOnce()).getWeather(eq(CITY), anyString());
    }
}
