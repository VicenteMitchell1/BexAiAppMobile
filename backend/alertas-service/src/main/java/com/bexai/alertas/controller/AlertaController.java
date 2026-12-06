package com.bexai.alertas.controller;

import com.bexai.alertas.model.Alerta;
import com.bexai.alertas.service.AlertaService;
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
@RequestMapping("/api/alertas")
@CrossOrigin(origins = "*")
public class AlertaController {

    private final AlertaService alertaService;

    public AlertaController(AlertaService alertaService) {
        this.alertaService = alertaService;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
            "service", "alertas-service",
            "status", "UP",
            "alertasActivas", alertaService.listarActivas().size()
        );
    }

    @GetMapping
    public List<Alerta> listarTodas(@RequestParam(required = false, defaultValue = "false") boolean soloActivas) {
        return soloActivas ? alertaService.listarActivas() : alertaService.listarTodas();
    }

    @GetMapping("/quiebres")
    public List<Alerta> listarQuiebres() {
        return alertaService.listarActivas();
    }

    @GetMapping("/{id}")
    public Alerta obtener(@PathVariable Integer id) {
        return alertaService.obtenerPorId(id);
    }

    @PostMapping
    public ResponseEntity<Alerta> crear(@Valid @RequestBody Alerta alerta) {
        return ResponseEntity.status(HttpStatus.CREATED).body(alertaService.crearOActualizarAlerta(alerta));
    }

    @PutMapping("/{id}")
    public Alerta actualizar(@PathVariable Integer id, @Valid @RequestBody Alerta alerta) {
        return alertaService.actualizarAlerta(id, alerta);
    }

    @PatchMapping("/{id}/resolver")
    public Alerta resolver(@PathVariable Integer id, @RequestBody(required = false) Map<String, Boolean> body) {
        boolean resuelta = body == null || body.getOrDefault("resuelta", true);
        return alertaService.cambiarEstadoResuelta(id, resuelta);
    }

    @PostMapping("/producto/{productoId}/resolver")
    public ResponseEntity<Void> resolverPorProducto(@PathVariable Integer productoId) {
        alertaService.resolverPorProducto(productoId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        alertaService.eliminarAlerta(id);
        return ResponseEntity.noContent().build();
    }
}
