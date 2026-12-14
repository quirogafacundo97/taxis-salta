package com.unsa.taxis.controller;

import com.unsa.taxis.config.SecurityConfig;
import com.unsa.taxis.service.AsignacionChoferVehiculoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AsignacionChoferVehiculoController.class)
@Import(SecurityConfig.class)
class AsignacionChoferVehiculoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AsignacionChoferVehiculoService asignacionService;

    @Test
    @WithMockUser(username = "admin", authorities = "ROLE_ADMIN")
    void debePermitirAUnAdminListarAsignacionesVigentes() throws Exception {
        when(asignacionService.listarVigentes()).thenReturn(List.of());

        mockMvc.perform(get("/api/asignaciones"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "auditor", authorities = "ROLE_AUDITOR_AMT")
    void debePermitirAUnAuditorListarAsignacionesVigentes() throws Exception {
        when(asignacionService.listarVigentes()).thenReturn(List.of());

        mockMvc.perform(get("/api/asignaciones"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "admin", authorities = "ROLE_ADMIN")
    void debePermitirAUnAdminConsultarHistorial() throws Exception {
        when(asignacionService.listarHistorial()).thenReturn(List.of());

        mockMvc.perform(get("/api/asignaciones/historial"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "auditor", authorities = "ROLE_AUDITOR_AMT")
    void debeDenegarAUnAuditorConsultarHistorial() throws Exception {
        mockMvc.perform(get("/api/asignaciones/historial"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "auditor", authorities = "ROLE_AUDITOR_AMT")
    void debeDenegarAUnAuditorCrearAsignaciones() throws Exception {
        mockMvc.perform(post("/api/asignaciones"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "auditor", authorities = "ROLE_AUDITOR_AMT")
    void debeDenegarAUnAuditorLiberarAsignaciones() throws Exception {
        mockMvc.perform(put("/api/asignaciones/1/liberar"))
                .andExpect(status().isForbidden());
    }
}