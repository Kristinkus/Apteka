package com.apteka.apteka.application;

import com.apteka.apteka.api.dto.CatalogDtos;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * Расчёт расстояния между точками: маршрут Yandex Routing API при валидном ключе, иначе формула Haversine.
 */
@Service
public class GeoService {
    /** Радиус Земли в километрах для геодезической оценки расстояния. */
    private static final double EARTH_RADIUS_KM = 6371.0;

    private final RestClient restClient;
    /** API-ключ Yandex; значение {@code demo} или пустая строка включает только Haversine. */
    private final String apiKey;
    /** Режим Router API Яндекса: {@code driving}, {@code walking} и др. */
    private final String routingMode;

    /**
     * @param restClient HTTP-клиент для вызова Yandex Routing API
     * @param apiKey ключ API; при {@code demo} или пустом значении используется только Haversine
     * @param routingMode режим маршрута (по умолчанию {@code driving}, как в картах для проезда к точке)
     */
    public GeoService(
            RestClient restClient,
            @Value("${app.yandex.api-key}") String apiKey,
            @Value("${app.yandex.routing-mode:driving}") String routingMode) {
        this.restClient = restClient;
        this.apiKey = apiKey;
        this.routingMode = normalizeRoutingMode(routingMode);
    }

    private static String normalizeRoutingMode(String mode) {
        if (mode == null || mode.isBlank()) {
            return "driving";
        }
        return mode.trim().toLowerCase();
    }

    /**
     * Расчёт дистанции через Yandex Routing API (waypoints: lat,lon).
     * При ошибке API — fallback на формулу Haversine.
     */
    public CatalogDtos.DistanceResponse distance(double fromLat, double fromLon, double toLat, double toLon) {
        if ("demo".equals(apiKey) || apiKey == null || apiKey.isBlank()) {
            return new CatalogDtos.DistanceResponse(haversineKm(fromLat, fromLon, toLat, toLon));
        }
        // Формат waypoints: широта,долгота|… (WGS84), см. документацию Router API.
        String waypoints = "%.6f,%.6f|%.6f,%.6f".formatted(fromLat, fromLon, toLat, toLon);
        String encodedWp = URLEncoder.encode(waypoints, StandardCharsets.UTF_8);
        String url = "https://api.routing.yandex.net/v2/route?apikey=%s&waypoints=%s&mode=%s"
                .formatted(apiKey, encodedWp, URLEncoder.encode(routingMode, StandardCharsets.UTF_8));
        if ("driving".equals(routingMode) || "truck".equals(routingMode)) {
            url += "&traffic=disabled";
        }
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restClient.get().uri(url).retrieve().body(Map.class);
            if (response == null) return new CatalogDtos.DistanceResponse(haversineKm(fromLat, fromLon, toLat, toLon));
            Object errs = response.get("errors");
            if (errs instanceof List<?> list && !list.isEmpty()) {
                return new CatalogDtos.DistanceResponse(haversineKm(fromLat, fromLon, toLat, toLon));
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> route = (Map<String, Object>) response.get("route");
            if (route == null) return new CatalogDtos.DistanceResponse(haversineKm(fromLat, fromLon, toLat, toLon));
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> legs = (List<Map<String, Object>>) route.get("legs");
            if (legs == null || legs.isEmpty()) return new CatalogDtos.DistanceResponse(haversineKm(fromLat, fromLon, toLat, toLon));
            double totalMeters = 0;
            for (Map<String, Object> leg : legs) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> steps = (List<Map<String, Object>>) leg.get("steps");
                if (steps != null) {
                    for (Map<String, Object> step : steps) {
                        Object len = step.get("length");
                        if (len instanceof Number n) totalMeters += n.doubleValue();
                    }
                }
            }
            return new CatalogDtos.DistanceResponse(totalMeters > 0 ? totalMeters / 1000.0 : haversineKm(fromLat, fromLon, toLat, toLon));
        } catch (Exception ex) {
            return new CatalogDtos.DistanceResponse(haversineKm(fromLat, fromLon, toLat, toLon));
        }
    }

    /** Вычисление ортодромического расстояния между двумя точками на сфере (в километрах). */
    private static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_KM * c;
    }
}
