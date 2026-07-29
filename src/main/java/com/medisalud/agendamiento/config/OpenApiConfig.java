package com.medisalud.agendamiento.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("MediSalud - API de Agendamiento de Citas Médicas")
                        .description("API REST para registro de médicos y pacientes, reserva, "
                                + "cancelación, reprogramación y consulta de citas. "
                                + "Implementa las reglas de negocio RN-01 a RN-06: horario de "
                                + "atención por franjas de 30 minutos, no duplicidad de reservas "
                                + "y penalizaciones por cancelación tardía.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Equipo MediSalud")
                                .email("dev@medisalud.com")))
                .servers(List.of(new Server()
                        .url("http://localhost:8080")
                        .description("Entorno local")));
    }
}
