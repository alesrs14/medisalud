package com.medisalud.agendamiento.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.medisalud.agendamiento.common.MensajeResolver;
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
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ResourceBundleMessageSource;


@ExtendWith(MockitoExtension.class)
class CitaServiceTest {

    private static final Clock RELOJ_FIJO =
            Clock.fixed(Instant.parse("2026-08-03T13:00:00Z"), ZoneOffset.UTC);

    private static final LocalDateTime FRANJA_VALIDA = LocalDateTime.of(2026, 8, 4, 10, 0);

    @Mock
    private CitaRepository citaRepository;
    @Mock
    private PacienteRepository pacienteRepository;
    @Mock
    private MedicoRepository medicoRepository;
    @Mock
    private PenalizacionRepository penalizacionRepository;

    private final CitaMapper citaMapper = Mappers.getMapper(CitaMapper.class);

    private CitaService citaService;

    @BeforeEach
    void setUp() {
        citaService = new CitaService(citaRepository, pacienteRepository, medicoRepository,
                penalizacionRepository, citaMapper, RELOJ_FIJO, mensajeResolver());
    }

    private static MensajeResolver mensajeResolver() {
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("messages");
        messageSource.setDefaultEncoding("UTF-8");
        return new MensajeResolver(messageSource);
    }

    private Medico medico() {
        return Medico.builder().id(1L).nombreCompleto("Dra. María González")
                .especialidad("Cardiología").build();
    }

    private Paciente paciente() {
        return Paciente.builder().id(1L).nombreCompleto("Juan Pérez")
                .documento("12345678").telefono("3001234567").email("juan@test.com").build();
    }

    private Cita citaProgramada(LocalDateTime fechaHora) {
        return Cita.builder().id(5L).paciente(paciente()).medico(medico())
                .fechaHora(fechaHora).estado(EstadoCita.PROGRAMADA).build();
    }

    @Test
    @DisplayName("Reserva exitosa en una franja válida y libre")
    void reservaExitosa() {
        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente()));
        when(medicoRepository.findById(1L)).thenReturn(Optional.of(medico()));
        when(penalizacionRepository.countByPacienteIdAndFechaRegistroAfter(eq(1L), any()))
                .thenReturn(0L);
        when(citaRepository.existsByMedicoIdAndFechaHoraAndEstado(
                1L, FRANJA_VALIDA, EstadoCita.PROGRAMADA)).thenReturn(false);
        when(citaRepository.existsByPacienteIdAndFechaHoraAndEstado(
                1L, FRANJA_VALIDA, EstadoCita.PROGRAMADA)).thenReturn(false);
        when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> {
            Cita c = inv.getArgument(0);
            c.setId(100L);
            return c;
        });

        CitaResponse response = citaService.reservar(new CitaRequest(1L, 1L, FRANJA_VALIDA));

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.estado()).isEqualTo(EstadoCita.PROGRAMADA);
        assertThat(response.fechaHora()).isEqualTo(FRANJA_VALIDA);
        assertThat(response.medicoNombre()).isEqualTo("Dra. María González");
        verify(citaRepository).save(any(Cita.class));
    }

    @Test
    @DisplayName("Falla con 404 si el paciente no existe")
    void fallaSiPacienteNoExiste() {
        when(pacienteRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> citaService.reservar(new CitaRequest(99L, 1L, FRANJA_VALIDA)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Paciente");
        verify(citaRepository, never()).save(any());
    }

    @Test
    @DisplayName("RN-02: falla si el médico ya tiene una cita en la franja")
    void fallaSiFranjaDelMedicoOcupada() {
        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente()));
        when(medicoRepository.findById(1L)).thenReturn(Optional.of(medico()));
        when(penalizacionRepository.countByPacienteIdAndFechaRegistroAfter(eq(1L), any()))
                .thenReturn(0L);
        when(citaRepository.existsByMedicoIdAndFechaHoraAndEstado(
                1L, FRANJA_VALIDA, EstadoCita.PROGRAMADA)).thenReturn(true);

        assertThatThrownBy(() -> citaService.reservar(new CitaRequest(1L, 1L, FRANJA_VALIDA)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("médico");
        verify(citaRepository, never()).save(any());
    }

    @Test
    @DisplayName("RN-04: falla si el paciente ya tiene una cita en la misma franja")
    void fallaSiPacienteTieneCitaEnLaFranja() {
        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente()));
        when(medicoRepository.findById(1L)).thenReturn(Optional.of(medico()));
        when(penalizacionRepository.countByPacienteIdAndFechaRegistroAfter(eq(1L), any()))
                .thenReturn(0L);
        when(citaRepository.existsByMedicoIdAndFechaHoraAndEstado(
                1L, FRANJA_VALIDA, EstadoCita.PROGRAMADA)).thenReturn(false);
        when(citaRepository.existsByPacienteIdAndFechaHoraAndEstado(
                1L, FRANJA_VALIDA, EstadoCita.PROGRAMADA)).thenReturn(true);

        assertThatThrownBy(() -> citaService.reservar(new CitaRequest(1L, 1L, FRANJA_VALIDA)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("paciente");
        verify(citaRepository, never()).save(any());
    }

    @Test
    @DisplayName("RN-05: falla si el paciente tiene 3 penalizaciones en los últimos 30 días")
    void fallaSiPacienteBloqueado() {
        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente()));
        when(medicoRepository.findById(1L)).thenReturn(Optional.of(medico()));
        when(penalizacionRepository.countByPacienteIdAndFechaRegistroAfter(eq(1L), any()))
                .thenReturn(3L);

        assertThatThrownBy(() -> citaService.reservar(new CitaRequest(1L, 1L, FRANJA_VALIDA)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("penalizaciones");
        verify(citaRepository, never()).save(any());
    }

    @Test
    @DisplayName("RN-01: falla si la franja está fuera del horario laboral")
    void fallaSiFranjaEnDomingo() {
        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente()));
        when(medicoRepository.findById(1L)).thenReturn(Optional.of(medico()));
        when(penalizacionRepository.countByPacienteIdAndFechaRegistroAfter(eq(1L), any()))
                .thenReturn(0L);

        LocalDateTime domingo = LocalDateTime.of(2026, 8, 9, 10, 0);
        assertThatThrownBy(() -> citaService.reservar(new CitaRequest(1L, 1L, domingo)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("franja");
        verify(citaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Falla si la cita se intenta agendar en el pasado")
    void fallaSiFechaEnPasado() {
        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente()));
        when(medicoRepository.findById(1L)).thenReturn(Optional.of(medico()));
        when(penalizacionRepository.countByPacienteIdAndFechaRegistroAfter(eq(1L), any()))
                .thenReturn(0L);

        LocalDateTime pasado = LocalDateTime.of(2026, 8, 3, 9, 0);
        assertThatThrownBy(() -> citaService.reservar(new CitaRequest(1L, 1L, pasado)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("pasado");
        verify(citaRepository, never()).save(any());
    }

    @Test
    @DisplayName("RN-05: cancelar con menos de 2 horas de antelación genera penalización")
    void cancelacionTardiaGeneraPenalizacion() {
        Cita cita = citaProgramada(LocalDateTime.of(2026, 8, 3, 14, 0));
        when(citaRepository.findById(5L)).thenReturn(Optional.of(cita));
        when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));

        CitaResponse response = citaService.cancelar(5L);

        assertThat(response.estado()).isEqualTo(EstadoCita.CANCELADA);
        assertThat(response.fechaCancelacion())
                .isEqualTo(LocalDateTime.of(2026, 8, 3, 13, 0));
        verify(penalizacionRepository).save(any(Penalizacion.class));
    }

    @Test
    @DisplayName("RN-05: cancelar con más de 2 horas de antelación no genera penalización")
    void cancelacionAnticipadaNoGeneraPenalizacion() {
        Cita cita = citaProgramada(LocalDateTime.of(2026, 8, 4, 10, 0));
        when(citaRepository.findById(5L)).thenReturn(Optional.of(cita));
        when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));

        CitaResponse response = citaService.cancelar(5L);

        assertThat(response.estado()).isEqualTo(EstadoCita.CANCELADA);
        verify(penalizacionRepository, never()).save(any());
    }

    @Test
    @DisplayName("RN-05: cancelar exactamente 2 horas antes no genera penalización")
    void cancelacionExactamenteDosHorasAntesNoGeneraPenalizacion() {
        Cita cita = citaProgramada(LocalDateTime.of(2026, 8, 3, 15, 0));
        when(citaRepository.findById(5L)).thenReturn(Optional.of(cita));
        when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));

        citaService.cancelar(5L);

        verify(penalizacionRepository, never()).save(any());
    }

    @Test
    @DisplayName("No se puede cancelar una cita que no está PROGRAMADA")
    void noSePuedeCancelarCitaYaCancelada() {
        Cita cita = citaProgramada(FRANJA_VALIDA);
        cita.setEstado(EstadoCita.CANCELADA);
        when(citaRepository.findById(5L)).thenReturn(Optional.of(cita));

        assertThatThrownBy(() -> citaService.cancelar(5L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("PROGRAMADA");
        verify(citaRepository, never()).save(any());
    }

    @Test
    @DisplayName("RN-06: reprogramar cancela la cita anterior y crea una nueva")
    void reprogramarCancelaYCreaNuevaCita() {
        Cita original = citaProgramada(LocalDateTime.of(2026, 8, 4, 10, 0));
        LocalDateTime nuevaFranja = LocalDateTime.of(2026, 8, 4, 11, 0);

        when(citaRepository.findById(5L)).thenReturn(Optional.of(original));
        when(citaRepository.existsByMedicoIdAndFechaHoraAndEstado(
                1L, nuevaFranja, EstadoCita.PROGRAMADA)).thenReturn(false);
        when(citaRepository.existsByPacienteIdAndFechaHoraAndEstado(
                1L, nuevaFranja, EstadoCita.PROGRAMADA)).thenReturn(false);
        when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> {
            Cita c = inv.getArgument(0);
            if (c.getId() == null) {
                c.setId(200L);
            }
            return c;
        });

        CitaResponse response = citaService.reprogramar(5L, new ReprogramacionRequest(nuevaFranja));

        assertThat(response.id()).isEqualTo(200L);
        assertThat(response.estado()).isEqualTo(EstadoCita.PROGRAMADA);
        assertThat(response.fechaHora()).isEqualTo(nuevaFranja);
        assertThat(original.getEstado()).isEqualTo(EstadoCita.CANCELADA);
        verify(penalizacionRepository, never()).save(any());
    }

    @Test
    @DisplayName("RN-06: no se reprograma si la nueva franja está ocupada por el médico")
    void reprogramarFallaSiNuevaFranjaOcupada() {
        Cita original = citaProgramada(LocalDateTime.of(2026, 8, 4, 10, 0));
        LocalDateTime nuevaFranja = LocalDateTime.of(2026, 8, 4, 11, 0);

        when(citaRepository.findById(5L)).thenReturn(Optional.of(original));
        when(citaRepository.existsByMedicoIdAndFechaHoraAndEstado(
                1L, nuevaFranja, EstadoCita.PROGRAMADA)).thenReturn(true);

        assertThatThrownBy(() ->
                citaService.reprogramar(5L, new ReprogramacionRequest(nuevaFranja)))
                .isInstanceOf(ConflictException.class);
        assertThat(original.getEstado()).isEqualTo(EstadoCita.PROGRAMADA);
        verify(citaRepository, never()).save(any());
    }
}
