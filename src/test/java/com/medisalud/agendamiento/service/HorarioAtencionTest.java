package com.medisalud.agendamiento.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HorarioAtencionTest {

    @Test
    @DisplayName("Un lunes a las 08:00 es una franja válida (apertura)")
    void lunesAperturaEsValida() {
        assertThat(HorarioAtencion.esFranjaValida(LocalDateTime.of(2026, 8, 3, 8, 0))).isTrue();
    }

    @Test
    @DisplayName("Un lunes a las 17:30 es la última franja válida del día")
    void lunesUltimaFranjaEsValida() {
        assertThat(HorarioAtencion.esFranjaValida(LocalDateTime.of(2026, 8, 3, 17, 30))).isTrue();
    }

    @Test
    @DisplayName("Un lunes a las 18:00 no es válida (hora de cierre)")
    void lunesCierreNoEsValida() {
        assertThat(HorarioAtencion.esFranjaValida(LocalDateTime.of(2026, 8, 3, 18, 0))).isFalse();
    }

    @Test
    @DisplayName("Un lunes a las 07:30 no es válida (antes de apertura)")
    void lunesAntesDeAperturaNoEsValida() {
        assertThat(HorarioAtencion.esFranjaValida(LocalDateTime.of(2026, 8, 3, 7, 30))).isFalse();
    }

    @Test
    @DisplayName("Una hora no alineada a bloques de 30 minutos no es válida")
    void horaNoAlineadaNoEsValida() {
        assertThat(HorarioAtencion.esFranjaValida(LocalDateTime.of(2026, 8, 3, 10, 15))).isFalse();
    }

    @Test
    @DisplayName("Una franja con segundos no es válida (debe ser el inicio exacto)")
    void franjaConSegundosNoEsValida() {
        assertThat(HorarioAtencion.esFranjaValida(LocalDateTime.of(2026, 8, 3, 10, 0, 30))).isFalse();
    }

    @Test
    @DisplayName("Un sábado a las 12:30 es la última franja válida")
    void sabadoUltimaFranjaEsValida() {
        assertThat(HorarioAtencion.esFranjaValida(LocalDateTime.of(2026, 8, 8, 12, 30))).isTrue();
    }

    @Test
    @DisplayName("Un sábado a las 13:00 no es válida (cierre de sábado)")
    void sabadoCierreNoEsValida() {
        assertThat(HorarioAtencion.esFranjaValida(LocalDateTime.of(2026, 8, 8, 13, 0))).isFalse();
    }

    @Test
    @DisplayName("Un domingo no tiene franjas válidas")
    void domingoNoEsValido() {
        assertThat(HorarioAtencion.esFranjaValida(LocalDateTime.of(2026, 8, 9, 10, 0))).isFalse();
    }
}
