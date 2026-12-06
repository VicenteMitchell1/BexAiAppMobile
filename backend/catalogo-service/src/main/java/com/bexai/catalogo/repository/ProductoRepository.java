package com.bexai.catalogo.repository;

import com.bexai.catalogo.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Integer> {
    List<Producto> findByTiendaIdOrderByNombreAsc(Integer tiendaId);
    List<Producto> findAllByOrderByNombreAsc();
    Optional<Producto> findFirstByCodigoBarrasAndTiendaId(String codigoBarras, Integer tiendaId);
    List<Producto> findByCodigoBarras(String codigoBarras);

    @Query("SELECT p FROM Producto p WHERE p.stockActual <= p.stockMinimo ORDER BY p.stockActual ASC")
    List<Producto> findProductosConQuiebre();
}
