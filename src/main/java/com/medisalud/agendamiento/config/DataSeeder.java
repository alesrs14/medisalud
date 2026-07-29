package com.medisalud.agendamiento.config;

import com.medisalud.agendamiento.entity.Medico;
import com.medisalud.agendamiento.repository.MedicoRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final MedicoRepository medicoRepository;

    @Override
    public void run(String... args) {
        if (medicoRepository.count() > 0) {
            log.info("Carga inicial omitida: ya existen médicos registrados");
            return;
        }

        List<Medico> medicos = List.of(
                Medico.builder()
                        .nombreCompleto("Dra. María González")
                        .especialidad("Cardiología")
                        .telefono("555-1001")
                        .email("maria.gonzalez@medisalud.com")
                        .build(),
                Medico.builder()
                        .nombreCompleto("Dr. Carlos Ruiz")
                        .especialidad("Pediatría")
                        .telefono("555-1002")
                        .email("carlos.ruiz@medisalud.com")
                        .build(),
                Medico.builder()
                        .nombreCompleto("Dra. Ana López")
                        .especialidad("Dermatología")
                        .telefono("555-1003")
                        .email("ana.lopez@medisalud.com")
                        .build());

        medicoRepository.saveAll(medicos);
        log.info("Carga inicial completada: {} médicos registrados", medicos.size());
    }
}
