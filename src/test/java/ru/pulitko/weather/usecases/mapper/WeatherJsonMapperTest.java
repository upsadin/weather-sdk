package ru.pulitko.weather.usecases.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import ru.pulitko.weather.api.exception.InvalidResponseException;

import static org.junit.jupiter.api.Assertions.*;

class WeatherJsonMapperTest {

    @Test
    void mapCorrectJson() {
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

        JsonNode node = null;
        try {
            node = om.readTree(raw);
        } catch (JsonProcessingException e) {
            fail(e);
        }

        JsonNode mapped = WeatherJsonMapper.map(node);
        assertEquals("Clouds", mapped.get("weather").get("main").asText());
        assertEquals(269.6, mapped.get("temperature").get("temp").asDouble());
        assertEquals("Zocca", mapped.get("name").asText());
    }

    @Test
    void mapNullOrInvalidThrows() {
        assertThrows(InvalidResponseException.class, () -> WeatherJsonMapper.map(null));
        assertThrows(InvalidResponseException.class, () -> WeatherJsonMapper.map(
                new ObjectMapper().createObjectNode().put("invalid", "json")
        ));
    }

}