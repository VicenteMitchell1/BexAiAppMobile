package com.bexai.alertas.service;

import com.bexai.alertas.model.Alerta;
import com.bexai.alertas.repository.AlertaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Service
public class AlertaService {

    private final AlertaRepository alertaRepository;

    public AlertaService(AlertaRepository alertaRepository) {
        this.alertaRepository = alertaRepository;
    }

    public List<Alerta> listarTodas() {
        return alertaRepository.findAllByOrderByIdDesc();
    }

    public List<Alerta> listarActivas() {
        return alertaRepository.findByResueltaFalseOrderByIdDesc();
    }

    public Alerta obtenerPorId(Integer id) {
        return alertaRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Alerta no encontrada con id " + id));
    }

    @Transactional
    public Alerta crearOActualizarAlerta(Alerta alerta) {
        String fecha = (alerta.getFechaAlerta() == null || alerta.getFechaAlerta().isBlank())
            ? Instant.now().toString()
            : alerta.getFechaAlerta();

        var existente = alertaRepository.findFirstByProductoIdAndResueltaFalse(alerta.getProductoId());
        if (existente.isPresent()) {
            Alerta actual = existente.get();
            actual.setStockActual(alerta.getStockActual());
            actual.setStockMinimo(alerta.getStockMinimo());
            actual.setNombreProducto(alerta.getNombreProducto());
            actual.setFechaAlerta(fecha);
            return alertaRepository.save(actual);
        }

        alerta.setId(null);
        alerta.setFechaAlerta(fecha);
        if (alerta.getResuelta() == null) {
            alerta.setResuelta(false);
        }
        return alertaRepository.save(alerta);
    }

    @Transactional
    public Alerta actualizarAlerta(Integer id, Alerta datos) {
        Alerta actual = obtenerPorId(id);
        actual.setNombreProducto(datos.getNombreProducto());
        actual.setStockActual(datos.getStockActual());
        actual.setStockMinimo(datos.getStockMinimo());
        if (datos.getResuelta() != null) {
            actual.setResuelta(datos.getResuelta());
        }
        return alertaRepository.save(actual);
    }

    @Transactional
    public Alerta cambiarEstadoResuelta(Integer id, boolean resuelta) {
        Alerta actual = obtenerPorId(id);
        actual.setResuelta(resuelta);
        return alertaRepository.save(actual);
    }

    @Transactional
    public void resolverPorProducto(Integer productoId) {
        alertaRepository.findFirstByProductoIdAndResueltaFalse(productoId).ifPresent(alerta -> {
            alerta.setResuelta(true);
            alertaRepository.save(alerta);
        });
    }

    @Transactional
    public void eliminarAlerta(Integer id) {
        Alerta actual = obtenerPorId(id);
        alertaRepository.delete(actual);
    }
}
