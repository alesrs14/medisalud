package com.medisalud.agendamiento.service;

import com.medisalud.agendamiento.common.MensajeResolver;
import com.medisalud.agendamiento.common.TipoRecurso;
import com.medisalud.agendamiento.dto.request.CitaRequest;
import com.medisalud.agendamiento.dto.request.ReprogramacionRequest;
import com.medisalud.agendamiento.dto.response.CitaResponse;
import com.medisalud.agendamiento.entity.Cita;
import com.medisalud.agendamiento.entity.EstadoCita;
import com.medisalud.agendamiento.entity.Medico;
import com.medisalud.agendamiento.entity.Paciente;
import com.medisalud.agendamiento.entity.Penalizacion;
import com.medisalud.agendamiento.exception.BusinessRuleException;
import com.medisalud.agendamiento.exception.ConflictException;
import com.medisalud.agendamiento.exception.ResourceNotFoundException;
import com.medisalud.agendamiento.mapper.CitaMapper;
import com.medisalud.agendamiento.repository.CitaRepository;
import com.medisalud.agendamiento.repository.MedicoRepository;
import com.medisalud.agendamiento.repository.PacienteRepository;
import com.medisalud.agendamiento.repository.PenalizacionRepository;
import com.medisalud.agendamiento.repository.spec.CitaSpecifications;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class CitaService {

    private static final int HORAS_MINIMAS_CANCELACION = 2;
    private static final int MAX_PENALIZACIONES = 3;
    private static final int DIAS_VENTANA_PENALIZACION = 30;

    private final CitaRepository citaRepository;
    private final PacienteRepository pacienteRepository;
    private final MedicoRepository medicoRepository;
    private final PenalizacionRepository penalizacionRepository;
    private final CitaMapper citaMapper;
    private final Clock clock;
    private final MensajeResolver mensajes;

    @Transactional
    public CitaResponse reservar(CitaRequest request) {
        Paciente paciente = pacienteRepository.findById(request.pacienteId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        mensajes.recursoNoEncontrado(TipoRecurso.PACIENTE, request.pacienteId())));
        Medico medico = medicoRepository.findById(request.medicoId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        mensajes.recursoNoEncontrado(TipoRecurso.MEDICO, request.medicoId())));

        validarFechaNacimiento(paciente);                                   // RN-03
        validarPacienteSinBloqueo(paciente.getId());                        // RN-05 (bloqueo)
        validarFranjaHoraria(request.fechaHora());                          // RN-01
        validarDisponibilidadFranja(medico.getId(), paciente.getId(),
                request.fechaHora());                                       // RN-02 y RN-04

        Cita cita = citaRepository.save(Cita.builder()
                .paciente(paciente)
                .medico(medico)
                .fechaHora(request.fechaHora())
                .estado(EstadoCita.PROGRAMADA)
                .build());

        log.info("Cita {} reservada: paciente={}, medico={}, fechaHora={}",
                cita.getId(), paciente.getId(), medico.getId(), cita.getFechaHora());
        return citaMapper.toResponse(cita);
    }

    @Transactional
    public CitaResponse cancelar(Long citaId) {
        Cita cita = citaRepository.findById(citaId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        mensajes.recursoNoEncontrado(TipoRecurso.CITA, citaId)));
        return citaMapper.toResponse(cancelarInterna(cita));
    }

    @Transactional
    public CitaResponse reprogramar(Long citaId, ReprogramacionRequest request) {
        Cita citaOriginal = citaRepository.findById(citaId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        mensajes.recursoNoEncontrado(TipoRecurso.CITA, citaId)));

        if (citaOriginal.getEstado() != EstadoCita.PROGRAMADA) {
            throw new ConflictException(mensajes.get(
                    "error.cita.estadoInvalidoReprogramar", citaOriginal.getEstado()));
        }

        LocalDateTime nuevaFechaHora = request.nuevaFechaHora();
        validarFranjaHoraria(nuevaFechaHora);
        validarDisponibilidadFranja(citaOriginal.getMedico().getId(),
                citaOriginal.getPaciente().getId(), nuevaFechaHora);

        cancelarInterna(citaOriginal);

        Cita nuevaCita = citaRepository.save(Cita.builder()
                .paciente(citaOriginal.getPaciente())
                .medico(citaOriginal.getMedico())
                .fechaHora(nuevaFechaHora)
                .estado(EstadoCita.PROGRAMADA)
                .build());

        log.info("Cita {} reprogramada: nueva cita {} en {}",
                citaId, nuevaCita.getId(), nuevaFechaHora);
        return citaMapper.toResponse(nuevaCita);
    }

    @Transactional(readOnly = true)
    public List<CitaResponse> listar(Long medicoId, Long pacienteId, EstadoCita estado,
                                     LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        Specification<Cita> spec = (root, query, cb) -> cb.conjunction();
        if (medicoId != null) {
            spec = spec.and(CitaSpecifications.deMedico(medicoId));
        }
        if (pacienteId != null) {
            spec = spec.and(CitaSpecifications.dePaciente(pacienteId));
        }
        if (estado != null) {
            spec = spec.and(CitaSpecifications.conEstado(estado));
        }
        if (fechaInicio != null) {
            spec = spec.and(CitaSpecifications.desde(fechaInicio));
        }
        if (fechaFin != null) {
            spec = spec.and(CitaSpecifications.hasta(fechaFin));
        }
        return citaMapper.toResponseList(citaRepository.findAll(spec, Sort.by("fechaHora")));
    }

    @Transactional(readOnly = true)
    public CitaResponse obtenerPorId(Long id) {
        return citaRepository.findById(id)
                .map(citaMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        mensajes.recursoNoEncontrado(TipoRecurso.CITA, id)));
    }
    private Cita cancelarInterna(Cita cita) {
        if (cita.getEstado() != EstadoCita.PROGRAMADA) {
            throw new ConflictException(
                    mensajes.get("error.cita.estadoInvalidoCancelar", cita.getEstado()));
        }

        LocalDateTime ahora = LocalDateTime.now(clock);
        cita.setEstado(EstadoCita.CANCELADA);
        cita.setFechaCancelacion(ahora);

        boolean cancelacionTardia = ahora.isAfter(
                cita.getFechaHora().minusHours(HORAS_MINIMAS_CANCELACION));
        if (cancelacionTardia) {
            penalizacionRepository.save(Penalizacion.builder()
                    .paciente(cita.getPaciente())
                    .cita(cita)
                    .fechaRegistro(ahora)
                    .motivo(mensajes.get("penalizacion.motivo.cancelacionTardia",
                            HORAS_MINIMAS_CANCELACION))
                    .build());
            log.warn("Cancelación tardía de la cita {}: se registra penalización para el paciente {}",
                    cita.getId(), cita.getPaciente().getId());
        } else {
            log.info("Cita {} cancelada sin penalización", cita.getId());
        }
        return citaRepository.save(cita);
    }

    private void validarFechaNacimiento(Paciente paciente) {
        LocalDate nacimiento = paciente.getFechaNacimiento();
        if (nacimiento != null && nacimiento.isAfter(LocalDate.now(clock))) {
            throw new BusinessRuleException(mensajes.get("error.paciente.fechaNacimientoFutura"));
        }
    }

    private void validarPacienteSinBloqueo(Long pacienteId) {
        LocalDateTime limite = LocalDateTime.now(clock).minusDays(DIAS_VENTANA_PENALIZACION);
        long penalizaciones = penalizacionRepository
                .countByPacienteIdAndFechaRegistroAfter(pacienteId, limite);
        if (penalizaciones >= MAX_PENALIZACIONES) {
            log.warn("Reserva rechazada: paciente {} bloqueado con {} penalizaciones en {} días",
                    pacienteId, penalizaciones, DIAS_VENTANA_PENALIZACION);
            throw new ConflictException(mensajes.get("error.paciente.bloqueadoPenalizaciones",
                    penalizaciones, DIAS_VENTANA_PENALIZACION));
        }
    }

    private void validarFranjaHoraria(LocalDateTime fechaHora) {
        if (fechaHora.isBefore(LocalDateTime.now(clock))) {
            throw new BusinessRuleException(mensajes.get("error.cita.fechaPasada"));
        }
        if (!HorarioAtencion.esFranjaValida(fechaHora)) {
            throw new BusinessRuleException(mensajes.get("error.cita.franjaInvalida"));
        }
    }

    private void validarDisponibilidadFranja(Long medicoId, Long pacienteId,
                                             LocalDateTime fechaHora) {
        if (citaRepository.existsByMedicoIdAndFechaHoraAndEstado(
                medicoId, fechaHora, EstadoCita.PROGRAMADA)) {
            throw new ConflictException(mensajes.get("error.cita.medicoOcupado"));
        }
        if (citaRepository.existsByPacienteIdAndFechaHoraAndEstado(
                pacienteId, fechaHora, EstadoCita.PROGRAMADA)) {
            throw new ConflictException(mensajes.get("error.cita.pacienteOcupado"));
        }
    }
}
