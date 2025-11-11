package ru.pulitko.weather.usecases.impl;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.pulitko.weather.api.client.ApiClient;
import ru.pulitko.weather.api.exception.SdkException;
import ru.pulitko.weather.usecases.mapper.WeatherJsonMapper;
import ru.pulitko.weather.usecases.strategy.OnDemandUpdateStrategy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SimpleWeatherSdkTest {

    private static final String API_KEY = "test";
    private static final String CITY = "berlin";

    private SimpleWeatherSdk sdk;
    private ApiClient mockApiClient;
    private JsonNode rawJson;
    private JsonNode mappedJson;

    private MockedStatic<WeatherJsonMapper> mapperMock;

    @BeforeEach
    void setup() throws Exception {
        mockApiClient = mock(ApiClient.class);

        sdk = new SimpleWeatherSdk(API_KEY, mockApiClient);
        sdk.setStrategy(new OnDemandUpdateStrategy());

        ObjectMapper om = new ObjectMapper();
        rawJson = om.readTree("""
        { "name": "Berlin", "main": { "temp": 10 } }
        """);
        mappedJson = om.readTree("""
        { "city": "Berlin", "temperature": 10 }
        """);

        when(mockApiClient.getWeather(CITY, API_KEY)).thenReturn(rawJson);

        mapperMock = mockStatic(WeatherJsonMapper.class);
        mapperMock.when(() -> WeatherJsonMapper.map(rawJson)).thenReturn(mappedJson);
    }

    @AfterEach
    void tearDown() {
        mapperMock.close();
        sdk.close();
    }

    @Test
    void firstCallFetchesFromApiAndCaches() throws SdkException {
        JsonNode result = sdk.getWeather(CITY);

        assertEquals(mappedJson, result);
        verify(mockApiClient, times(1)).getWeather(CITY, API_KEY);
        assertTrue(sdk.getCache().get(CITY).isPresent());
    }

    @Test
    void secondCallUsesCache() throws SdkException {
        InOrder inOrder = inOrder(mockApiClient);
        sdk.getWeather(CITY);
        inOrder.verify(mockApiClient).getWeather(eq(CITY), eq(API_KEY));
        sdk.getWeather(CITY);
        inOrder.verify(mockApiClient, timeout(1000)).getWeather(eq(CITY), eq(API_KEY));
    }

    @Test
    void updateWeatherForCityRefreshesCache() {
        sdk.updateWeatherForCity(CITY);

        verify(mockApiClient, atLeastOnce()).getWeather(CITY, API_KEY);
        assertEquals(mappedJson, sdk.getCache().get(CITY).orElse(null));
    }

    @Test
    void updateAllCachedCitiesCallsApiForEach() {
        sdk.getCache().put(CITY, mappedJson);

        sdk.updateWeatherForAllCachedCity();

        verify(mockApiClient, times(1)).getWeather(CITY, API_KEY);
    }

}