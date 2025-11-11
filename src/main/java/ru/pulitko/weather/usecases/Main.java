package ru.pulitko.weather.usecases;

import ru.pulitko.weather.api.Mode;
import ru.pulitko.weather.api.WeatherSdk;
import ru.pulitko.weather.usecases.factory.WeatherSdkFactory;

public class Main {
    public static void main(String[] args) {
        String apiKey = "YOUR_API_KEY";
        WeatherSdk sdk = WeatherSdkFactory.create(apiKey, Mode.ON_DEMAND);
//        WeatherSdk sdk = WeatherSdkFactory.create(apiKey, Mode.POLLING);
        System.out.println(sdk.getWeather("Berlin"));
        WeatherSdkFactory.destroy(sdk);
    }
}
