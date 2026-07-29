package com.medisalud.agendamiento.repository;

import com.medisalud.agendamiento.entity.Cita;
import com.medisalud.agendamiento.entity.EstadoCita;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface CitaRepository extends JpaRepository<Cita, Long>, JpaSpecificationExecutor<Cita> {

    boolean existsByMedicoIdAndFechaHoraAndEstado(Long medicoId, LocalDateTime fechaHora, EstadoCita estado);

    boolean existsByPacienteIdAndFechaHoraAndEstado(Long pacienteId, LocalDateTime fechaHora, EstadoCita estado);

    List<Cita> findByMedicoIdAndEstadoAndFechaHoraBetween(
            Long medicoId, EstadoCita estado, LocalDateTime inicio, LocalDateTime fin);
}
