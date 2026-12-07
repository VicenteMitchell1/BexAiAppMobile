package com.bexai.movimientos.repository;

import com.bexai.movimientos.model.Movimiento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovimientoRepository extends JpaRepository<Movimiento, Integer> {
    List<Movimiento> findTop100ByOrderByFechaHoraUtcDesc();
    List<Movimiento> findByTiendaIdOrderByFechaHoraUtcDesc(Integer tiendaId);
}
