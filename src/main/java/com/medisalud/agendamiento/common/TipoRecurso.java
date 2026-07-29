package com.medisalud.agendamiento.common;

import lombok.Getter;


@Getter
public enum TipoRecurso {

    PACIENTE("error.recurso.paciente"),
    MEDICO("error.recurso.medico"),
    CITA("error.recurso.cita");

    private final String claveMensaje;

    TipoRecurso(String claveMensaje) {
        this.claveMensaje = claveMensaje;
    }
}
