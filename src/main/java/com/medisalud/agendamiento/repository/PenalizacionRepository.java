package com.medisalud.agendamiento.repository;

import com.medisalud.agendamiento.entity.Penalizacion;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PenalizacionRepository extends JpaRepository<Penalizacion, Long> {

    long countByPacienteIdAndFechaRegistroAfter(Long pacienteId, LocalDateTime fecha);
}
