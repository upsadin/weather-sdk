package ru.pulitko.weather.usecases.factory;

import org.junit.jupiter.api.Test;
import ru.pulitko.weather.api.Mode;
import ru.pulitko.weather.api.WeatherSdk;
import ru.pulitko.weather.api.exception.InvalidArgumentException;
import ru.pulitko.weather.api.exception.SdkException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

class WeatherSdkFactoryTest {

    @Test
    void createSdkWithDifferentKeysCreatesSeparateInstances() throws SdkException {
        WeatherSdk sdk1 = WeatherSdkFactory.create("key1", Mode.ON_DEMAND);
        WeatherSdk sdk2 = WeatherSdkFactory.create("key2", Mode.ON_DEMAND);

        assertNotSame(sdk1, sdk2);
        assertEquals("key1", sdk1.getApiKey());
        assertEquals("key2", sdk2.getApiKey());

        WeatherSdkFactory.destroy(sdk1);
        WeatherSdkFactory.destroy(sdk2);
    }

    @Test
    void createSdkWithSameKeyDifferentModeThrows() throws SdkException {
        WeatherSdk sdk1 = WeatherSdkFactory.create("key", Mode.ON_DEMAND);

        InvalidArgumentException ex = assertThrows(
                InvalidArgumentException.class,
                () -> WeatherSdkFactory.create("key", Mode.POLLING)
        );
        assertTrue(ex.getMessage().contains("already created with different mode"));

        WeatherSdkFactory.destroy(sdk1);
    }

    @Test
    void destroySdkRemovesInstanceAndCallsClose() throws SdkException {
        WeatherSdk sdk = spy(WeatherSdkFactory.create("key", Mode.ON_DEMAND));

        WeatherSdkFactory.destroy(sdk);

        assertThrows(InvalidArgumentException.class, () ->
                WeatherSdkFactory.destroy(sdk)
        );
        verify(sdk).close();
    }

}