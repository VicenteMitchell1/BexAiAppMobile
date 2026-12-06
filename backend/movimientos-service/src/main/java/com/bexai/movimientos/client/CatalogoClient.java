package com.bexai.movimientos.client;

import com.bexai.movimientos.dto.ProductoDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class CatalogoClient {

    private final RestClient restClient;

    public CatalogoClient(@Value("${bexai.services.catalogo-url}") String catalogoUrl) {
        this.restClient = RestClient.builder().baseUrl(catalogoUrl).build();
    }

    public ProductoDto obtenerProducto(Integer productoId) {
        return restClient.get()
            .uri("/api/productos/{id}", productoId)
            .retrieve()
            .body(ProductoDto.class);
    }

    public ProductoDto actualizarStock(Integer productoId, Integer nuevoStock) {
        return restClient.patch()
            .uri("/api/productos/{id}/stock", productoId)
            .body(Map.of("stockActual", nuevoStock))
            .retrieve()
            .body(ProductoDto.class);
    }
}
