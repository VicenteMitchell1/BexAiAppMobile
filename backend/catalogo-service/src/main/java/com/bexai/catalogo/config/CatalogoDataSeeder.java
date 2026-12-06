package com.bexai.catalogo.config;

import com.bexai.catalogo.model.Producto;
import com.bexai.catalogo.model.Tienda;
import com.bexai.catalogo.repository.ProductoRepository;
import com.bexai.catalogo.repository.TiendaRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class CatalogoDataSeeder {

    @Bean
    CommandLineRunner seedCatalogo(TiendaRepository tiendaRepo, ProductoRepository productoRepo) {
        return args -> {
            if (tiendaRepo.count() == 0) {
                List<Tienda> tiendas = tiendaRepo.saveAll(List.of(
                    new Tienda("Tienda Central Santiago", "TIENDA", "Av. Libertador Bernardo O'Higgins 1234", -33.4489, -70.6693, true),
                    new Tienda("Sucursal Providencia", "SUCURSAL", "Av. Providencia 2140", -33.4265, -70.6108, true),
                    new Tienda("Bodega Maipu", "BODEGA", "Camino a Melipilla 8900", -33.5105, -70.7575, true),
                    new Tienda("Sucursal Vina del Mar", "SUCURSAL", "Av. Valparaiso 456", -33.0153, -71.5509, true)
                ));

                if (productoRepo.count() == 0) {
                    for (Tienda tienda : tiendas) {
                        Integer tid = tienda.getId();
                        productoRepo.saveAll(List.of(
                            new Producto("7801234567890", "ELEC-001", "Parlante Bluetooth Pro", "Electronica", "Parlante portatil 20W", 29990.0, 45, 10, tid),
                            new Producto("7801234567891", "ELEC-002", "Cargador USB-C Rapido", "Electronica", "Cargador 65W con cable", 15990.0, 120, 20, tid),
                            new Producto("7809876543210", "HOG-001", "Set Sartenes Ceramica", "Hogar", "Set de 3 sartenes", 34990.0, 30, 5, tid),
                            new Producto("7802222333444", "ALM-001", "Cafe Molido 1kg", "Alimentos", "Cafe tostado medio", 8990.0, 200, 50, tid),
                            new Producto("7803333444556", "FER-001", "Taladro Percutor 750W", "Ferreteria", "Taladro con maletin", 39990.0, 2, 5, tid),
                            new Producto("7805555666777", "ELEC-003", "Audifonos Inalambricos", "Electronica", "Cancelacion de ruido", 44990.0, 8, 10, tid)
                        ));
                    }
                }
            }
        };
    }
}
