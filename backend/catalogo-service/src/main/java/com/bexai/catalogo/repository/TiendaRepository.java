package com.bexai.catalogo.repository;

import com.bexai.catalogo.model.Tienda;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TiendaRepository extends JpaRepository<Tienda, Integer> {
    List<Tienda> findByActivaTrueOrderByNombreAsc();
}
