package com.medisalud.agendamiento.service;

import com.medisalud.agendamiento.common.MensajeResolver;
import com.medisalud.agendamiento.common.TipoRecurso;
import com.medisalud.agendamiento.dto.response.DisponibilidadResponse;
import com.medisalud.agendamiento.dto.response.FranjaDisponibleResponse;
import com.medisalud.agendamiento.entity.Cita;
import com.medisalud.agendamiento.entity.EstadoCita;
import com.medisalud.agendamiento.entity.Medico;
import com.medisalud.agendamiento.exception.BusinessRuleException;
import com.medisalud.agendamiento.exception.ResourceNotFoundException;
import com.medisalud.agendamiento.repository.CitaRepository;
import com.medisalud.agendamiento.repository.MedicoRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class DisponibilidadService {

    private static final int MAX_DIAS_RANGO = 31;

    private final MedicoRepository medicoRepository;
    private final CitaRepository citaRepository;
    private final Clock clock;
    private final MensajeResolver mensajes;

    @Transactional(readOnly = true)
    public DisponibilidadResponse consultarDisponibilidad(Long medicoId,
                                                          LocalDate fechaInicio,
                                                          LocalDate fechaFin) {
        Medico medico = medicoRepository.findById(medicoId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        mensajes.recursoNoEncontrado(TipoRecurso.MEDICO, medicoId)));

        validarRango(fechaInicio, fechaFin);

        LocalDateTime ahora = LocalDateTime.now(clock);
        Set<LocalDateTime> franjasOcupadas = citaRepository
                .findByMedicoIdAndEstadoAndFechaHoraBetween(
                        medicoId,
                        EstadoCita.PROGRAMADA,
                        fechaInicio.atStartOfDay(),
                        fechaFin.plusDays(1).atStartOfDay())
                .stream()
                .map(Cita::getFechaHora)
                .collect(Collectors.toSet());

        List<FranjaDisponibleResponse> franjas = new ArrayList<>();
        for (LocalDate dia = fechaInicio; !dia.isAfter(fechaFin); dia = dia.plusDays(1)) {
            LocalTime cierre = HorarioAtencion.cierreDelDia(dia.getDayOfWeek());
            if (cierre == null) {
                continue; // domingo: sin atención
            }
            for (LocalTime hora = HorarioAtencion.APERTURA; hora.isBefore(cierre);
                    hora = hora.plusMinutes(HorarioAtencion.DURACION_FRANJA_MINUTOS)) {
                LocalDateTime inicioFranja = dia.atTime(hora);
                boolean disponible = !franjasOcupadas.contains(inicioFranja)
                        && !inicioFranja.isBefore(ahora);
                if (disponible) {
                    franjas.add(new FranjaDisponibleResponse(inicioFranja,
                            inicioFranja.plusMinutes(HorarioAtencion.DURACION_FRANJA_MINUTOS)));
                }
            }
        }

        log.info("Disponibilidad consultada: medico={}, rango={} a {}, franjasDisponibles={}",
                medicoId, fechaInicio, fechaFin, franjas.size());
        return new DisponibilidadResponse(medico.getId(), medico.getNombreCompleto(),
                fechaInicio, fechaFin, franjas.size(), franjas);
    }

    private void validarRango(LocalDate fechaInicio, LocalDate fechaFin) {
        if (fechaFin.isBefore(fechaInicio)) {
            throw new BusinessRuleException(mensajes.get("error.disponibilidad.rangoInvertido"));
        }
        if (ChronoUnit.DAYS.between(fechaInicio, fechaFin) > MAX_DIAS_RANGO) {
            throw new BusinessRuleException(
                    mensajes.get("error.disponibilidad.rangoExcedido", MAX_DIAS_RANGO));
        }
    }
}
