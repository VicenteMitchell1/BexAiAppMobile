package com.bexai.gateway.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class GatewayHealthController {

    private final RestClient restClient;
    private final String catalogoUrl;
    private final String movimientosUrl;
    private final String alertasUrl;

    public GatewayHealthController(
        @Value("${bexai.services.catalogo-url}") String catalogoUrl,
        @Value("${bexai.services.movimientos-url}") String movimientosUrl,
        @Value("${bexai.services.alertas-url}") String alertasUrl
    ) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(2000);
        this.restClient = RestClient.builder().requestFactory(factory).build();
        this.catalogoUrl = catalogoUrl;
        this.movimientosUrl = movimientosUrl;
        this.alertasUrl = alertasUrl;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> servicios = new LinkedHashMap<>();
        servicios.put("catalogo", checkService(catalogoUrl + "/api/catalogo/health"));
        servicios.put("movimientos", checkService(movimientosUrl + "/api/movimientos/health"));
        servicios.put("alertas", checkService(alertasUrl + "/api/alertas/health"));

        boolean todosActivos = servicios.values().stream()
            .filter(Map.class::isInstance)
            .map(m -> ((Map<?, ?>) m).get("status"))
            .allMatch("UP"::equals);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("service", "api-gateway");
        result.put("status", todosActivos ? "UP" : "DEGRADED");
        result.put("timestamp", Instant.now().toString());
        result.put("microservices", servicios);
        return result;
    }

    private Map<String, Object> checkService(String url) {
        try {
            Map<String, Object> response = restClient.get()
                .uri(url)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
            return response != null ? response : Map.of("status", "DOWN");
        } catch (Exception ex) {
            return Map.of("status", "DOWN", "error", ex.getMessage() != null ? ex.getMessage() : "unreachable");
        }
    }
}
