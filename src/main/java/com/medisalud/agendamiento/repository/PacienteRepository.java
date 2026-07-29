package com.medisalud.agendamiento.repository;

import com.medisalud.agendamiento.entity.Paciente;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PacienteRepository extends JpaRepository<Paciente, Long> {

    boolean existsByDocumento(String documento);
}
