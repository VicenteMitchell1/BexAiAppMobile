package com.bexai.alertas.repository;

import com.bexai.alertas.model.Alerta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AlertaRepository extends JpaRepository<Alerta, Integer> {
    List<Alerta> findByResueltaFalseOrderByIdDesc();
    List<Alerta> findAllByOrderByIdDesc();
    Optional<Alerta> findFirstByProductoIdAndResueltaFalse(Integer productoId);
}
