package com.medisalud.agendamiento.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.medisalud.agendamiento.common.MensajeResolver;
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
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ResourceBundleMessageSource;

@ExtendWith(MockitoExtension.class)
class DisponibilidadServiceTest {

    private static final Clock RELOJ_FIJO =
            Clock.fixed(Instant.parse("2026-08-01T00:00:00Z"), ZoneOffset.UTC);

    private static final LocalDate LUNES = LocalDate.of(2026, 8, 3);
    private static final LocalDate SABADO = LocalDate.of(2026, 8, 8);
    private static final LocalDate DOMINGO = LocalDate.of(2026, 8, 9);

    @Mock
    private MedicoRepository medicoRepository;
    @Mock
    private CitaRepository citaRepository;

    private DisponibilidadService disponibilidadService;

    @BeforeEach
    void setUp() {
        disponibilidadService = new DisponibilidadService(
                medicoRepository, citaRepository, RELOJ_FIJO, mensajeResolver());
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

    @Test
    @DisplayName("Un día entre semana sin citas tiene 20 franjas de 08:00 a 18:00")
    void diaEntreSemanaTiene20Franjas() {
        when(medicoRepository.findById(1L)).thenReturn(Optional.of(medico()));
        when(citaRepository.findByMedicoIdAndEstadoAndFechaHoraBetween(
                eq(1L), eq(EstadoCita.PROGRAMADA), any(), any())).thenReturn(List.of());

        DisponibilidadResponse response =
                disponibilidadService.consultarDisponibilidad(1L, LUNES, LUNES);

        assertThat(response.totalFranjasDisponibles()).isEqualTo(20);
        assertThat(response.franjas().getFirst().inicio()).isEqualTo(LUNES.atTime(8, 0));
        assertThat(response.franjas().getLast().inicio()).isEqualTo(LUNES.atTime(17, 30));
        assertThat(response.franjas().getLast().fin()).isEqualTo(LUNES.atTime(18, 0));
    }

    @Test
    @DisplayName("Un sábado sin citas tiene 10 franjas de 08:00 a 13:00")
    void sabadoTiene10Franjas() {
        when(medicoRepository.findById(1L)).thenReturn(Optional.of(medico()));
        when(citaRepository.findByMedicoIdAndEstadoAndFechaHoraBetween(
                eq(1L), eq(EstadoCita.PROGRAMADA), any(), any())).thenReturn(List.of());

        DisponibilidadResponse response =
                disponibilidadService.consultarDisponibilidad(1L, SABADO, SABADO);

        assertThat(response.totalFranjasDisponibles()).isEqualTo(10);
        assertThat(response.franjas().getLast().inicio()).isEqualTo(SABADO.atTime(12, 30));
    }

    @Test
    @DisplayName("Un domingo no tiene franjas disponibles")
    void domingoSinFranjas() {
        when(medicoRepository.findById(1L)).thenReturn(Optional.of(medico()));
        when(citaRepository.findByMedicoIdAndEstadoAndFechaHoraBetween(
                eq(1L), eq(EstadoCita.PROGRAMADA), any(), any())).thenReturn(List.of());

        DisponibilidadResponse response =
                disponibilidadService.consultarDisponibilidad(1L, DOMINGO, DOMINGO);

        assertThat(response.totalFranjasDisponibles()).isZero();
    }

    @Test
    @DisplayName("RN-02/RF-04: las franjas ocupadas por citas PROGRAMADAS se excluyen")
    void franjasOcupadasSeExcluyen() {
        LocalDateTime ocupada = LUNES.atTime(10, 0);
        when(medicoRepository.findById(1L)).thenReturn(Optional.of(medico()));
        when(citaRepository.findByMedicoIdAndEstadoAndFechaHoraBetween(
                eq(1L), eq(EstadoCita.PROGRAMADA), any(), any()))
                .thenReturn(List.of(Cita.builder()
                        .fechaHora(ocupada).estado(EstadoCita.PROGRAMADA).build()));

        DisponibilidadResponse response =
                disponibilidadService.consultarDisponibilidad(1L, LUNES, LUNES);

        assertThat(response.totalFranjasDisponibles()).isEqualTo(19);
        assertThat(response.franjas())
                .extracting(FranjaDisponibleResponse::inicio)
                .doesNotContain(ocupada);
    }

    @Test
    @DisplayName("Falla si la fecha fin es anterior a la fecha inicio")
    void fallaSiRangoInvalido() {
        when(medicoRepository.findById(1L)).thenReturn(Optional.of(medico()));

        assertThatThrownBy(() ->
                disponibilidadService.consultarDisponibilidad(1L, SABADO, LUNES))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("Falla si el rango supera los 31 días")
    void fallaSiRangoDemasiadoAmplio() {
        when(medicoRepository.findById(1L)).thenReturn(Optional.of(medico()));

        assertThatThrownBy(() ->
                disponibilidadService.consultarDisponibilidad(1L, LUNES, LUNES.plusDays(40)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("Falla con 404 si el médico no existe")
    void fallaSiMedicoNoExiste() {
        when(medicoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                disponibilidadService.consultarDisponibilidad(99L, LUNES, LUNES))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
