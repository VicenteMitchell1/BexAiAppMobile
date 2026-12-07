package com.bexai.movimientos.config;

import com.bexai.movimientos.model.Movimiento;
import com.bexai.movimientos.repository.MovimientoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Instant;
import java.util.List;

@Configuration
public class MovimientoDataSeeder {

    @Bean
    CommandLineRunner seedMovimientos(MovimientoRepository movimientoRepo) {
        return args -> {
            if (movimientoRepo.count() == 0) {
                String ahora = Instant.now().toString();
                Movimiento m1 = new Movimiento();
                m1.setProductoId(1);
                m1.setTiendaId(1);
                m1.setTipoMovimiento("ENTRADA");
                m1.setCantidad(15);
                m1.setFechaHoraUtc(ahora);
                m1.setOperadorAnonimoId("BOD-01");
                m1.setObservaciones("Reposicion inicial de catalogo");

                Movimiento m2 = new Movimiento();
                m2.setProductoId(5);
                m2.setTiendaId(1);
                m2.setTipoMovimiento("SALIDA");
                m2.setCantidad(3);
                m2.setFechaHoraUtc(ahora);
                m2.setOperadorAnonimoId("OP-01");
                m2.setObservaciones("Despacho de sucursal");

                movimientoRepo.saveAll(List.of(m1, m2));
            }
        };
    }
}
