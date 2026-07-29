package com.medisalud.agendamiento.repository;

import com.medisalud.agendamiento.entity.Medico;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicoRepository extends JpaRepository<Medico, Long> {
}
