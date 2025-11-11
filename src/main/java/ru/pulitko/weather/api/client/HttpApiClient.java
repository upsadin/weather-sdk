package ru.pulitko.weather.api.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.pulitko.weather.api.exception.*;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * HTTP client implementation for OpenWeather API.
 */
public class HttpApiClient implements ApiClient {

    private final Logger log = LoggerFactory.getLogger(HttpApiClient.class);
    private final HttpClient httpClient;
    private final String baseUrl;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private static final String GEO_URL = "/geo/1.0/direct?q=%s&limit=1&appid=%s";
    private static final String WEATHER_URL
            = "/data/2.5/weather?lat=%f&lon=%f&appid=%s&units=metric";

    private static final int MAX_RETRIES = 3;
    private static final Duration RETRY_DELAY = Duration.ofSeconds(2);

    public HttpApiClient() {
        this.baseUrl = "https://api.openweathermap.org";
        this.httpClient = HttpClient.newHttpClient();
    }

    public HttpApiClient(String baseUrl) {
        this.baseUrl = baseUrl;
        this.httpClient = HttpClient.newHttpClient();
    }

    /*public HttpApiClient(HttpClient httpClient) {
        this.httpClient = httpClient;
    }*/

    /**
     * Fetches weather for a given city using the provided API key.
     * Performs geo lookup, then retrieves weather data.
     *
     * @param city   city name
     * @param apiKey API key to use
     * @return weather JSON normalized by SDK
     * @throws SdkException for network errors, parsing errors, or API errors.
     */
    public JsonNode getWeather(String city, String apiKey) throws SdkException {
        try {
            String encodedCity = URLEncoder.encode(city, StandardCharsets.UTF_8);
            String geoUrl = String.format(baseUrl + GEO_URL, encodedCity, apiKey);

            HttpRequest geoRequest = HttpRequest.newBuilder()
                    .uri(URI.create(geoUrl))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> geoResponse = executeWithRetry(geoRequest, "Search geo for" + city);
            if (geoResponse.statusCode() != 200) {
                log.warn("API responded with error: status={} body={}",
                        geoResponse.statusCode(), geoResponse.body());

                throw new ApiErrorException("Failed to get coordinates for city " + city + ": " + geoResponse.body());
            }

            JsonNode geoJson = objectMapper.readTree(geoResponse.body());
            if (!geoJson.isArray() || geoJson.isEmpty()) {
                log.warn("City {} not found", city);
                throw new CityNotFoundException("City not found: " + city);
            }

            double lat = geoJson.get(0).get("lat").asDouble();
            double lon = geoJson.get(0).get("lon").asDouble();

            String weatherUrl = String.format(baseUrl + WEATHER_URL, lat, lon, apiKey
            );

            HttpRequest weatherRequest = HttpRequest.newBuilder()
                    .uri(URI.create(weatherUrl))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> weatherResponse = httpClient.send(weatherRequest, HttpResponse.BodyHandlers.ofString());
            if (weatherResponse.statusCode() != 200) {
                log.warn("Weather API responded with status {} for city {}",
                        weatherResponse.statusCode(), city);
                throw new ApiErrorException("Failed to get weather for city " + city + ": " + weatherResponse.body());
            }

            return objectMapper.readTree(weatherResponse.body());


        } catch (NetworkException e) {
            throw e;
        } catch (IOException | InterruptedException e) {
            log.error("Network error fetching weather for city {}", city, e);
            throw new NetworkException("Network error", e);
        } catch (CityNotFoundException | ApiErrorException e) {
            log.warn("API error for city {}: {}", city, e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Failed to parse response for city {}", city, e);
            throw new InvalidResponseException("Failed to parse response", e);
        }
    }

    /**
     * Executes the provided function with retry logic.
     * <p>
     * If the function throws an exception that indicates a temporary failure
     * (e.g. network issues), the method retries execution up to the configured number
     * of attempts.
     * </p>
     *
     * <p>This method is used internally to improve resilience of API requests
     * to transient network errors or remote service instability.</p>
     *
     * @param request    executed request that sends with retry logic
     * @param logContext short description of the executed request,
     *                   used to enrich log messages for easier troubleshooting
     * @return the result of successfully executed action
     * @throws SdkException if all retry attempts fail or the action throws
     *                      a non-retryable exception
     * @see java.net.http.HttpClient
     * @see ApiClient
     */
    private HttpResponse<String> executeWithRetry(HttpRequest request, String logContext) throws SdkException {
        int attempt = 0;
        while (true) {
            try {
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 500) {
                    log.warn("[{}] Server failed ({}), attempt = {}", logContext,
                            response.statusCode(), attempt + 1);
                    throw new IOException("Server error");
                }

                return response;

            } catch (IOException | InterruptedException e) {
                attempt++;
                if (attempt > MAX_RETRIES) {
                    log.error("[{}] Server failed after {} attempt", logContext, attempt);
                    throw new NetworkException("Failed to execute request", e);
                }
                log.warn("[{}] Retrying after error {}", logContext, e.toString());
                sleep();
            }
        }
    }

    /**
     * Method for waiting between retries
     */
    private void sleep() {
        try {
            Thread.sleep(RETRY_DELAY.toMillis());
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Close client resources if any.
     * HttpClient in JDK 11 does not require explicit closure.
     */
    public void close() {
    }

}
