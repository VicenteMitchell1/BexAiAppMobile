package com.bexai.alertas.config;

import com.bexai.alertas.model.Alerta;
import com.bexai.alertas.repository.AlertaRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Instant;
import java.util.List;

@Configuration
public class AlertaDataSeeder {

    @Bean
    CommandLineRunner seedAlertas(AlertaRepository alertaRepo) {
        return args -> {
            if (alertaRepo.count() == 0) {
                String ahora = Instant.now().toString();
                alertaRepo.saveAll(List.of(
                    new Alerta(5, "Taladro Percutor 750W", 1, 2, 5, ahora, false),
                    new Alerta(6, "Audifonos Inalambricos", 1, 8, 10, ahora, false)
                ));
            }
        };
    }
}
