package ru.pulitko.weather.api.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import org.junit.jupiter.api.*;
import ru.pulitko.weather.api.exception.ApiErrorException;
import ru.pulitko.weather.api.exception.CityNotFoundException;
import ru.pulitko.weather.api.exception.NetworkException;
import ru.pulitko.weather.api.exception.SdkException;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.junit.jupiter.api.Assertions.*;

class HttpApiClientTest {
    private static final String API_KEY = "test-api-key";
    private WireMockServer wireMockServer;
    private HttpApiClient apiClient;

    @BeforeEach
    void setup() {
        wireMockServer = new WireMockServer(8089);
        wireMockServer.start();
        configureFor("localhost", 8089);

        apiClient = new HttpApiClient("http://localhost:8089");
    }

    @AfterEach
    void cleanup() {
        if (apiClient != null) {
            apiClient.close();
        }
        if (wireMockServer != null) {
            wireMockServer.stop();
        }
    }


    @Test
    void testGetWeatherSuccess() {
        String city = "London";
        String apiKey = "123";

        wireMockServer.stubFor(get(urlMatching("/geo/1.0/direct.*"))
                .willReturn(okJson("[{\"lat\": 51.5074, \"lon\": -0.1278}]")));

        wireMockServer.stubFor(get(urlMatching("/data/2.5/weather.*"))
                .willReturn(okJson("{\"main\": {\"temp\": 10}}")));

        JsonNode result = apiClient.getWeather(city, apiKey);

        assertNotNull(result);
        assertTrue(result.has("main"));
    }

    @Test
    void testRetrySuccessAfterFailure(){
        wireMockServer.stubFor(get(urlMatching("/geo/1.0/direct.*"))
                .inScenario("retry")
                .whenScenarioStateIs(Scenario.STARTED)
                .willReturn(aResponse().withStatus(500))
                .willSetStateTo("retry1"));

        wireMockServer.stubFor(get(urlMatching("/geo/1.0/direct.*"))
                .inScenario("retry")
                .whenScenarioStateIs("retry1")
                .willReturn(okJson("[{\"lat\": 1, \"lon\": 2}]")));

        wireMockServer.stubFor(get(urlMatching("/data/2.5/weather.*"))
                .willReturn(okJson("{\"main\":{\"temp\": 20}}")));

        JsonNode result = apiClient.getWeather("City", "Key");

        assertEquals(20, result.get("main").get("temp").asInt());
    }

    @Test
    void testRetryExhaustedThrows() {
        wireMockServer.stubFor(get(urlMatching("/geo/1.0/direct.*"))
                .willReturn(aResponse().withStatus(500)));

        assertThrows(NetworkException.class, () ->
                apiClient.getWeather("City", "Key")
        );
    }

    @Test
    void testGetWeatherReturnsExpectedJson() throws SdkException {
        String city = "Berlin";

        stubFor(get(urlPathEqualTo("/geo/1.0/direct"))
                .withQueryParam("q", equalTo(city))
                .withQueryParam("limit", equalTo("1"))
                .withQueryParam("appid", equalTo(API_KEY))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withBody("[{\"lat\":52.520000,\"lon\":13.405000}]")));

        stubFor(get(urlPathEqualTo("/data/2.5/weather"))
                .withQueryParam("lat", equalTo("52,520000"))
                .withQueryParam("lon", equalTo("13,405000"))
                .withQueryParam("appid", equalTo(API_KEY))
                .withQueryParam("units", equalTo("metric"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withBody("{\"weather\":[{\"main\":\"Clouds\",\"description\":\"scattered clouds\"}]," +
                                "\"main\":{\"temp\":269.6,\"feels_like\":267.57}," +
                                "\"visibility\":10000," +
                                "\"wind\":{\"speed\":1.38}," +
                                "\"dt\":1675744800," +
                                "\"sys\":{\"sunrise\":1675751262,\"sunset\":1675787560}," +
                                "\"timezone\":3600," +
                                "\"name\":\"Berlin\"}")));

        JsonNode result = apiClient.getWeather(city, API_KEY);

        assertNotNull(result);
        assertEquals("Berlin", result.get("name").asText());
        assertEquals("Clouds", result.get("weather").get(0).get("main").asText());
    }

    @Test
    void testCityNotFoundThrows() {
        String city = "UnknownCity";

        stubFor(get(urlPathEqualTo("/geo/1.0/direct"))
                .withQueryParam("q", equalTo(city))
                .withQueryParam("limit", equalTo("1"))
                .withQueryParam("appid", equalTo(API_KEY))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withBody("[]")));
        assertThrows(CityNotFoundException.class, () -> apiClient.getWeather(city, API_KEY));
    }

    @Test
    void testApiErrorThrows() {
        String city = "Berlin";

        stubFor(get(urlPathEqualTo("/geo/1.0/direct"))
                .withQueryParam("q", equalTo(city))
                .withQueryParam("limit", equalTo("1"))
                .withQueryParam("appid", equalTo(API_KEY))
                .willReturn(aResponse()
                        .withStatus(401)
                        .withBody("{\"cod\":401,\"message\":\"Invalid API key\"}")));

        ApiErrorException ex = assertThrows(ApiErrorException.class, () -> apiClient.getWeather(city, API_KEY));
        assertTrue(ex.getMessage().contains("Failed to get coordinates"));
    }
}
