package com.bexai.movimientos.controller;

import com.bexai.movimientos.model.Movimiento;
import com.bexai.movimientos.service.MovimientoService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/movimientos")
@CrossOrigin(origins = "*")
public class MovimientoController {

    private final MovimientoService movimientoService;

    public MovimientoController(MovimientoService movimientoService) {
        this.movimientoService = movimientoService;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
            "service", "movimientos-service",
            "status", "UP",
            "movimientos", movimientoService.contarTotal()
        );
    }

    @GetMapping
    public List<Movimiento> listarRecientes() {
        return movimientoService.listarRecientes();
    }

    @GetMapping({"/tienda/{tiendaId}", "/auditoria/{tiendaId}"})
    public List<Movimiento> listarPorTienda(@PathVariable Integer tiendaId) {
        return movimientoService.listarPorTienda(tiendaId);
    }

    @GetMapping("/{id}")
    public Movimiento obtener(@PathVariable Integer id) {
        return movimientoService.obtenerPorId(id);
    }

    @PostMapping({"", "/registrar"})
    public ResponseEntity<Movimiento> registrar(@Valid @RequestBody Movimiento movimiento) {
        return ResponseEntity.status(HttpStatus.CREATED).body(movimientoService.registrar(movimiento));
    }

    @PutMapping("/{id}")
    public Movimiento actualizar(
        @PathVariable Integer id,
        @RequestBody Map<String, String> body
    ) {
        return movimientoService.actualizarObservaciones(id, body.get("observaciones"));
    }

    @PatchMapping("/{id}/observaciones")
    public Movimiento actualizarObservaciones(
        @PathVariable Integer id,
        @RequestBody Map<String, String> body
    ) {
        return movimientoService.actualizarObservaciones(id, body.get("observaciones"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        movimientoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
