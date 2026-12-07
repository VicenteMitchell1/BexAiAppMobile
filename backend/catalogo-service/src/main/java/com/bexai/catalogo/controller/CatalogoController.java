package com.bexai.catalogo.controller;

import com.bexai.catalogo.model.Producto;
import com.bexai.catalogo.model.Tienda;
import com.bexai.catalogo.service.CatalogoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class CatalogoController {

    private final CatalogoService catalogoService;

    public CatalogoController(CatalogoService catalogoService) {
        this.catalogoService = catalogoService;
    }

    @GetMapping("/catalogo/health")
    public Map<String, Object> health() {
        return Map.of(
            "service", "catalogo-service",
            "status", "UP",
            "tiendas", catalogoService.listarTiendasActivas().size(),
            "productos", catalogoService.listarTodosProductos().size()
        );
    }

    @GetMapping("/tiendas")
    public List<Tienda> listarTiendas() {
        return catalogoService.listarTiendasActivas();
    }

    @GetMapping("/tiendas/{id}")
    public Tienda obtenerTienda(@PathVariable Integer id) {
        return catalogoService.obtenerTienda(id);
    }

    @PostMapping("/tiendas")
    public ResponseEntity<Tienda> crearTienda(@Valid @RequestBody Tienda tienda) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogoService.crearTienda(tienda));
    }

    @PutMapping("/tiendas/{id}")
    public Tienda actualizarTienda(@PathVariable Integer id, @Valid @RequestBody Tienda tienda) {
        return catalogoService.actualizarTienda(id, tienda);
    }

    @DeleteMapping("/tiendas/{id}")
    public ResponseEntity<Void> eliminarTienda(@PathVariable Integer id) {
        catalogoService.eliminarTienda(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/productos")
    public List<Producto> listarProductos() {
        return catalogoService.listarTodosProductos();
    }

    @GetMapping("/productos/{id}")
    public Producto obtenerProducto(@PathVariable Integer id) {
        return catalogoService.obtenerProducto(id);
    }

    @GetMapping("/productos/tienda/{tiendaId}")
    public List<Producto> listarProductosPorTienda(@PathVariable Integer tiendaId) {
        return catalogoService.listarProductosPorTienda(tiendaId);
    }

    @GetMapping("/productos/buscar")
    public Producto buscarProducto(
        @RequestParam String codigoBarras,
        @RequestParam(required = false, defaultValue = "0") Integer tiendaId
    ) {
        return catalogoService.buscarPorCodigo(codigoBarras, tiendaId);
    }

    @GetMapping("/productos/quiebres")
    public List<Producto> listarQuiebres() {
        return catalogoService.listarProductosConQuiebre();
    }

    @PostMapping("/productos")
    public ResponseEntity<Producto> crearProducto(@Valid @RequestBody Producto producto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogoService.crearProducto(producto));
    }

    @PutMapping("/productos/{id}")
    public Producto actualizarProducto(@PathVariable Integer id, @Valid @RequestBody Producto producto) {
        return catalogoService.actualizarProducto(id, producto);
    }

    @PatchMapping("/productos/{id}/stock")
    public Producto actualizarStock(@PathVariable Integer id, @RequestBody Map<String, Integer> body) {
        return catalogoService.actualizarStock(id, body.get("stockActual"));
    }

    @DeleteMapping("/productos/{id}")
    public ResponseEntity<Void> eliminarProducto(@PathVariable Integer id) {
        catalogoService.eliminarProducto(id);
        return ResponseEntity.noContent().build();
    }
}
