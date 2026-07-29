package com.medisalud.agendamiento.repository.spec;

import com.medisalud.agendamiento.entity.Cita;
import com.medisalud.agendamiento.entity.EstadoCita;
import java.time.LocalDateTime;
import org.springframework.data.jpa.domain.Specification;

public final class CitaSpecifications {

    private CitaSpecifications() {
    }

    public static Specification<Cita> deMedico(Long medicoId) {
        return (root, query, cb) -> cb.equal(root.get("medico").get("id"), medicoId);
    }

    public static Specification<Cita> dePaciente(Long pacienteId) {
        return (root, query, cb) -> cb.equal(root.get("paciente").get("id"), pacienteId);
    }

    public static Specification<Cita> conEstado(EstadoCita estado) {
        return (root, query, cb) -> cb.equal(root.get("estado"), estado);
    }

    public static Specification<Cita> desde(LocalDateTime fechaInicio) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("fechaHora"), fechaInicio);
    }

    public static Specification<Cita> hasta(LocalDateTime fechaFin) {
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("fechaHora"), fechaFin);
    }
}
