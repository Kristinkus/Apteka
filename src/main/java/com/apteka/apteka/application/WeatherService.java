package com.apteka.apteka.application;

import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * Интеграция с Open-Meteo API (бесплатно, без ключа).
 * Погода для Минска по умолчанию (координаты зашиты в URL).
 */
@Service
public class WeatherService {
    /** Запрос текущей погоды для региона Минска. */
    private static final String URL = "https://api.open-meteo.com/v1/forecast?latitude=53.9&longitude=27.5&current_weather=true";

    private final RestClient restClient;

    /** @param restClient клиент для GET-запроса к Open-Meteo */
    public WeatherService(RestClient restClient) {
        this.restClient = restClient;
    }

    /**
     * Возвращает объект {@code current_weather} из ответа API либо карту с ключом {@code error} при сбое или пустых данных.
     */
    public Map<String, Object> getCurrentWeather() {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restClient.get().uri(URL).retrieve().body(Map.class);
            if (response == null) return Map.of("error", "No data");
            Object current = response.get("current_weather");
            if (current instanceof Map) {
                return (Map<String, Object>) current;
            }
            return Map.of("error", "No current_weather");
        } catch (Exception ex) {
            return Map.of("error", "unavailable");
        }
    }
}
