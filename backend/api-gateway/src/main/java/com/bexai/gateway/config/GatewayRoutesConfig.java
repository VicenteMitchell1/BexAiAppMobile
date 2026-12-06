package com.bexai.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;
import static org.springframework.cloud.gateway.server.mvc.predicate.GatewayRequestPredicates.path;

@Configuration
public class GatewayRoutesConfig {

    @Value("${bexai.services.catalogo-url}")
    private String catalogoUrl;

    @Value("${bexai.services.movimientos-url}")
    private String movimientosUrl;

    @Value("${bexai.services.alertas-url}")
    private String alertasUrl;

    @Bean
    public RouterFunction<ServerResponse> catalogoRoutes() {
        return route("catalogo-service")
            .route(
                path("/api/catalogo/**").or(path("/api/tiendas/**")).or(path("/api/productos/**")),
                http(catalogoUrl)
            )
            .build();
    }

    @Bean
    public RouterFunction<ServerResponse> movimientosRoutes() {
        return route("movimientos-service")
            .route(path("/api/movimientos/**"), http(movimientosUrl))
            .build();
    }

    @Bean
    public RouterFunction<ServerResponse> alertasRoutes() {
        return route("alertas-service")
            .route(path("/api/alertas/**"), http(alertasUrl))
            .build();
    }
}
