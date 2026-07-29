package com.medisalud.agendamiento.common;

import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MensajeResolver {

    private final MessageSource messageSource;

    public String get(String clave, Object... args) {
        return messageSource.getMessage(clave, args, LocaleContextHolder.getLocale());
    }

    public String recursoNoEncontrado(TipoRecurso tipo, Object id) {
        return get("error.recurso.notFound", get(tipo.getClaveMensaje()), id);
    }
}
