package com.bexai.movimientos.service;

import com.bexai.movimientos.client.AlertasClient;
import com.bexai.movimientos.client.CatalogoClient;
import com.bexai.movimientos.dto.AlertaPayload;
import com.bexai.movimientos.dto.ProductoDto;
import com.bexai.movimientos.model.Movimiento;
import com.bexai.movimientos.repository.MovimientoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Service
public class MovimientoService {

    private final MovimientoRepository movimientoRepository;
    private final CatalogoClient catalogoClient;
    private final AlertasClient alertasClient;

    public MovimientoService(
        MovimientoRepository movimientoRepository,
        CatalogoClient catalogoClient,
        AlertasClient alertasClient
    ) {
        this.movimientoRepository = movimientoRepository;
        this.catalogoClient = catalogoClient;
        this.alertasClient = alertasClient;
    }

    public List<Movimiento> listarRecientes() {
        return movimientoRepository.findTop100ByOrderByFechaHoraUtcDesc();
    }

    public List<Movimiento> listarPorTienda(Integer tiendaId) {
        if (tiendaId == null || tiendaId <= 0) {
            return listarRecientes();
        }
        return movimientoRepository.findByTiendaIdOrderByFechaHoraUtcDesc(tiendaId);
    }

    public long contarTotal() {
        return movimientoRepository.count();
    }

    public Movimiento obtenerPorId(Integer id) {
        return movimientoRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Movimiento no encontrado"));
    }

    @Transactional
    public Movimiento registrar(Movimiento mov) {
        String tipo = mov.getTipoMovimiento().trim().toUpperCase();
        String operador = mov.getOperadorAnonimoId().trim().toUpperCase();
        String obs = mov.getObservaciones() != null ? mov.getObservaciones().trim() : "";

        if (("ENTRADA".equals(tipo) || "SALIDA".equals(tipo)) && mov.getCantidad() < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cantidad debe ser mayor a 0 para entradas y salidas");
        }

        if ("AJUSTE".equals(tipo)) {
            if (!operador.startsWith("BOD-") && !operador.startsWith("GER-")) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo Bodega o Gerencia pueden realizar ajustes");
            }
            if (obs.length() < 10) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El ajuste requiere motivo de al menos 10 caracteres");
            }
        }

        ProductoDto producto;
        try {
            producto = catalogoClient.obtenerProducto(mov.getProductoId());
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no existe en catalogo-service");
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No se pudo conectar con catalogo-service");
        }

        int nuevoStock = switch (tipo) {
            case "ENTRADA" -> producto.stockActual() + mov.getCantidad();
            case "SALIDA" -> producto.stockActual() - mov.getCantidad();
            case "AJUSTE", "CONTEO" -> mov.getCantidad();
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo de movimiento invalido");
        };

        if (nuevoStock < 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Stock insuficiente. Disponible: " + producto.stockActual()
            );
        }

        catalogoClient.actualizarStock(producto.id(), nuevoStock);

        String ahora = (mov.getFechaHoraUtc() == null || mov.getFechaHoraUtc().isBlank())
            ? Instant.now().toString()
            : mov.getFechaHoraUtc();

        mov.setId(null);
        mov.setTipoMovimiento(tipo);
        mov.setOperadorAnonimoId(operador);
        mov.setObservaciones(obs);
        mov.setFechaHoraUtc(ahora);

        Movimiento guardado = movimientoRepository.save(mov);

        if (nuevoStock <= producto.stockMinimo()) {
            alertasClient.notificarAlerta(new AlertaPayload(
                producto.id(),
                producto.nombre(),
                producto.tiendaId(),
                nuevoStock,
                producto.stockMinimo(),
                ahora,
                false
            ));
        } else {
            alertasClient.resolverAlertaPorProducto(producto.id());
        }

        return guardado;
    }

    @Transactional
    public Movimiento actualizarObservaciones(Integer id, String observaciones) {
        Movimiento actual = obtenerPorId(id);
        String limpias = observaciones != null ? observaciones.trim() : "";
        if ("AJUSTE".equals(actual.getTipoMovimiento()) && limpias.length() < 10) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El ajuste requiere al menos 10 caracteres de motivo");
        }
        actual.setObservaciones(limpias);
        return movimientoRepository.save(actual);
    }

    @Transactional
    public void eliminar(Integer id) {
        Movimiento actual = obtenerPorId(id);
        movimientoRepository.delete(actual);
    }
}
