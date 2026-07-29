package com.medisalud.agendamiento;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class CitaFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Flujo completo: reserva -> conflicto -> disponibilidad -> cancelación -> listado")
    void flujoCompletoDeReservaConflictoYCancelacion() throws Exception {
        long medicoId = crearMedico();

        long paciente1 = crearPaciente("Juan Pérez", "90000001", "juan.perez@test.com");
        long paciente2 = crearPaciente("Ana Gómez", "90000002", "ana.gomez@test.com");

        LocalDateTime franja = LocalDate.now()
                .with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                .atTime(10, 0);

        String citaJson = objectMapper.writeValueAsString(Map.of(
                "pacienteId", paciente1,
                "medicoId", medicoId,
                "fechaHora", franja.toString()));
        MvcResult citaResult = mockMvc.perform(post("/api/v1/citas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(citaJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PROGRAMADA"))
                .andExpect(jsonPath("$.medicoId").value(medicoId))
                .andReturn();
        long citaId = objectMapper
                .readTree(citaResult.getResponse().getContentAsString())
                .get("id").asLong();

        String citaConflicto = objectMapper.writeValueAsString(Map.of(
                "pacienteId", paciente2,
                "medicoId", medicoId,
                "fechaHora", franja.toString()));
        mockMvc.perform(post("/api/v1/citas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(citaConflicto))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").exists());

        mockMvc.perform(get("/api/v1/medicos/{id}/disponibilidad", medicoId)
                        .param("fechaInicio", franja.toLocalDate().toString())
                        .param("fechaFin", franja.toLocalDate().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFranjasDisponibles").value(19));

        mockMvc.perform(patch("/api/v1/citas/{id}/cancelar", citaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"))
                .andExpect(jsonPath("$.fechaCancelacion").exists());

        mockMvc.perform(get("/api/v1/medicos/{id}/disponibilidad", medicoId)
                        .param("fechaInicio", franja.toLocalDate().toString())
                        .param("fechaFin", franja.toLocalDate().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFranjasDisponibles").value(20));

        mockMvc.perform(get("/api/v1/citas")
                        .param("medicoId", String.valueOf(medicoId))
                        .param("estado", "CANCELADA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(citaId))
                .andExpect(jsonPath("$[0].estado").value("CANCELADA"));
    }

    @Test
    @DisplayName("El registro de paciente con datos inválidos devuelve 400 con detalle de campos")
    void registroDePacienteInvalidoDevuelve400() throws Exception {
        String invalido = objectMapper.writeValueAsString(Map.of(
                "nombreCompleto", "Al",
                "documento", "123",
                "telefono", "12",
                "email", "no-es-un-email"));

        mockMvc.perform(post("/api/v1/pacientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }

    @Test
    @DisplayName("Consultar una cita inexistente devuelve 404 con el contrato de error")
    void citaInexistenteDevuelve404() throws Exception {
        mockMvc.perform(get("/api/v1/citas/{id}", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").exists());
    }


    private long crearMedico() throws Exception {
        String medicoJson = objectMapper.writeValueAsString(Map.of(
                "nombreCompleto", "Dr. Prueba Integración",
                "especialidad", "Medicina General",
                "telefono", "555-9999",
                "email", "prueba.integracion@medisalud.com"));
        MvcResult result = mockMvc.perform(post("/api/v1/medicos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(medicoJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id").asLong();
    }

    private long crearPaciente(String nombre, String documento, String email) throws Exception {
        String pacienteJson = objectMapper.writeValueAsString(Map.of(
                "nombreCompleto", nombre,
                "documento", documento,
                "telefono", "3001234567",
                "email", email));
        MvcResult result = mockMvc.perform(post("/api/v1/pacientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pacienteJson))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id").asLong();
    }
}
