package ru.pulitko.weather.usecases.mapper;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.pulitko.weather.api.exception.InvalidResponseException;

public final class WeatherJsonMapper {
    private final static Logger log = LoggerFactory.getLogger(WeatherJsonMapper.class);

    private WeatherJsonMapper() {
    }

    private static final ObjectMapper mapper = new ObjectMapper();

    public static JsonNode map(JsonNode raw) {
        if (raw == null) {
            log.warn("Received null JSON from API");
            throw new InvalidResponseException("Received null JSON from API");
        }

        try {
            ObjectNode result = mapper.createObjectNode();

            JsonNode weatherArray = raw.get("weather");
            if (weatherArray == null || !weatherArray.isArray() || weatherArray.isEmpty()) {
                throw new InvalidResponseException("Missing 'weather' array");
            }
            JsonNode firstWeather = weatherArray.get(0);
            ObjectNode weatherNode = result.putObject("weather");
            weatherNode.put("main", firstWeather.get("main").asText());
            weatherNode.put("description", firstWeather.get("description").asText());

            JsonNode mainNode = raw.get("main");
            if (mainNode == null) {
                throw new InvalidResponseException("Missing 'main'");
            }
            ObjectNode temperature = result.putObject("temperature");
            temperature.put("temp", mainNode.get("temp").asDouble());
            temperature.put("feels_like", mainNode.get("feels_like").asDouble());

            result.put("visibility", raw.path("visibility").asInt());
            ObjectNode wind = result.putObject("wind");
            wind.put("speed", raw.path("wind").path("speed").asDouble());
            result.put("datetime", raw.path("dt").asLong());
            ObjectNode sys = result.putObject("sys");
            sys.put("sunrise", raw.path("sys").path("sunrise").asLong());
            sys.put("sunset", raw.path("sys").path("sunset").asLong());
            result.put("timezone", raw.path("timezone").asInt());
            result.put("name", raw.path("name").asText());

            return result;
        } catch (Exception e) {
            throw new InvalidResponseException("Failed to parse response", e);
        }
    }
}
