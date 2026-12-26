package com.belmonte.ms_conductores.config;

import com.belmonte.ms_conductores.model.Conductor;
import com.belmonte.ms_conductores.repository.ConductorRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.ArrayList;
import java.util.List;

/**
 * Carga 20 conductores inventados (el anexo prohíbe usar datos reales).
 * Solo corre en el perfil "dev" y únicamente si la tabla está vacía.
 * Su id es su posición en la lista, y con ese id los usan ms-auth, ms-vehiculos y ms-viajes: no cambiar el orden.
 */
@Slf4j
@Configuration
@Profile("dev")
public class DataInitializer {

    private static final List<String> NOMBRES = List.of(
            //los 4 primeros son los de la app Android
            "Juan Pérez", "Pedro Vidal", "Carla Muñoz", "Rodrigo Silva",
            "Marcela Fuentes", "Héctor Araya", "Patricia Lagos", "Cristián Bravo",
            "Daniela Pizarro", "Luis Contreras", "Andrea Saavedra", "Jorge Miranda",
            "Verónica Salas", "Sergio Tapia", "Natalia Vergara", "Raúl Cárdenas",
            "Claudia Ortiz", "Marcos Henríquez", "Javiera Poblete", "Óscar Valdés"
    );

    @Bean
    CommandLineRunner cargarConductores(ConductorRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                return;
            }
            List<Conductor> conductores = new ArrayList<>();
            for (int id = 1; id <= NOMBRES.size(); id++) {
                Conductor conductor = new Conductor();
                conductor.setNombre(NOMBRES.get(id - 1));
                //el 1 es la cuenta de prueba conductor@belmonte.cl (mismos emails que en ms-auth)
                conductor.setEmail(id == 1 ? "conductor@belmonte.cl" : "conductor" + id + "@ejemplo.test");
                conductor.setTelefono("+56 9 5555 " + (2000 + id));
                conductor.setNumeroLicencia(String.format("LIC-%08d", id));
                conductores.add(conductor);
            }
            repository.saveAll(conductores);
            log.info(">>> {} conductores sintéticos cargados", repository.count());
        };
    }
}
