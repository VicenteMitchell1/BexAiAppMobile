package com.bexai.movimientos.client;

import com.bexai.movimientos.dto.AlertaPayload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class AlertasClient {

    private static final Logger log = LoggerFactory.getLogger(AlertasClient.class);
    private final RestClient restClient;

    public AlertasClient(@Value("${bexai.services.alertas-url}") String alertasUrl) {
        this.restClient = RestClient.builder().baseUrl(alertasUrl).build();
    }

    public void notificarAlerta(AlertaPayload payload) {
        try {
            restClient.post()
                .uri("/api/alertas")
                .body(payload)
                .retrieve()
                .toBodilessEntity();
        } catch (Exception ex) {
            log.warn("No se pudo notificar alerta a alertas-service: {}", ex.getMessage());
        }
    }

    public void resolverAlertaPorProducto(Integer productoId) {
        try {
            restClient.post()
                .uri("/api/alertas/producto/{productoId}/resolver", productoId)
                .retrieve()
                .toBodilessEntity();
        } catch (Exception ex) {
            log.warn("No se pudo resolver alerta en alertas-service: {}", ex.getMessage());
        }
    }
}
