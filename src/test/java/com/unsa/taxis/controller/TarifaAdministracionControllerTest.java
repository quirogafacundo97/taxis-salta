package com.unsa.taxis.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.unsa.taxis.config.SecurityConfig;
import com.unsa.taxis.dto.CrearTarifasRequest;
import com.unsa.taxis.dto.TarifaDTO;
import com.unsa.taxis.exception.ConflictoTarifaException;
import com.unsa.taxis.model.TipoTarifa;
import com.unsa.taxis.service.TarifaAdministracionService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TarifaAdministracionController.class)
@Import(SecurityConfig.class)
class TarifaAdministracionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TarifaAdministracionService tarifaAdministracionService;

    @Test
    @WithMockUser(username = "admin", authorities = "ROLE_ADMIN")
    void debePermitirAUnAdminListarTarifas() throws Exception {

        TarifaDTO diurna = new TarifaDTO(
                1L,
                TipoTarifa.DIURNA,
                BigDecimal.valueOf(1176),
                BigDecimal.valueOf(118),
                LocalDate.of(2026, 10, 1),
                null
        );

        TarifaDTO nocturna = new TarifaDTO(
                2L,
                TipoTarifa.NOCTURNA,
                BigDecimal.valueOf(1411),
                BigDecimal.valueOf(142),
                LocalDate.of(2026, 10, 1),
                null
        );

        when(tarifaAdministracionService.listarTodas())
                .thenReturn(List.of(diurna, nocturna));

        mockMvc.perform(get("/api/tarifas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].tipo").value("DIURNA"))
                .andExpect(jsonPath("$[0].bajadaBandera").value(1176))
                .andExpect(jsonPath("$[0].valorFicha").value(118))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].tipo").value("NOCTURNA"))
                .andExpect(jsonPath("$[1].bajadaBandera").value(1411))
                .andExpect(jsonPath("$[1].valorFicha").value(142));

        verify(tarifaAdministracionService).listarTodas();
    }

    @Test
    @WithMockUser(username = "admin", authorities = "ROLE_ADMIN")
    void debePermitirAUnAdminCrearTarifas() throws Exception {

        CrearTarifasRequest request = new CrearTarifasRequest(
                LocalDate.of(2027, 1, 1),
                new CrearTarifasRequest.TarifaValoresRequest(
                        1500,
                        150
                ),
                new CrearTarifasRequest.TarifaValoresRequest(
                        1800,
                        180
                )
        );

        TarifaDTO diurna = new TarifaDTO(
                3L,
                TipoTarifa.DIURNA,
                BigDecimal.valueOf(1500),
                BigDecimal.valueOf(150),
                LocalDate.of(2027, 1, 1),
                null
        );

        TarifaDTO nocturna = new TarifaDTO(
                4L,
                TipoTarifa.NOCTURNA,
                BigDecimal.valueOf(1800),
                BigDecimal.valueOf(180),
                LocalDate.of(2027, 1, 1),
                null
        );

        when(tarifaAdministracionService.crear(
                any(CrearTarifasRequest.class)
        )).thenReturn(List.of(diurna, nocturna));

        mockMvc.perform(post("/api/tarifas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].tipo").value("DIURNA"))
                .andExpect(jsonPath("$[0].bajadaBandera").value(1500))
                .andExpect(jsonPath("$[0].valorFicha").value(150))
                .andExpect(jsonPath("$[1].tipo").value("NOCTURNA"))
                .andExpect(jsonPath("$[1].bajadaBandera").value(1800))
                .andExpect(jsonPath("$[1].valorFicha").value(180));

        verify(tarifaAdministracionService)
                .crear(any(CrearTarifasRequest.class));
    }

    @Test
    @WithMockUser(username = "admin", authorities = "ROLE_ADMIN")
    void noDebeCrearTarifasConDatosInvalidos() throws Exception {

        String request = """
                {
                    "fechaDesde": null,
                    "diurna": {
                        "bajadaBandera": 1500,
                        "valorFicha": 150
                    },
                    "nocturna": {
                        "bajadaBandera": 1800,
                        "valorFicha": 180
                    }
                }
                """;

        mockMvc.perform(post("/api/tarifas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").exists());

        verify(tarifaAdministracionService, never())
                .crear(any(CrearTarifasRequest.class));
    }

    @Test
    @WithMockUser(username = "admin", authorities = "ROLE_ADMIN")
    void debeRetornar409CuandoExisteUnConflictoDeVigencia() throws Exception {

        CrearTarifasRequest request = new CrearTarifasRequest(
                LocalDate.of(2027, 1, 1),
                new CrearTarifasRequest.TarifaValoresRequest(
                        1500,
                        150
                ),
                new CrearTarifasRequest.TarifaValoresRequest(
                        1800,
                        180
                )
        );

        when(tarifaAdministracionService.crear(
                any(CrearTarifasRequest.class)
        )).thenThrow(new ConflictoTarifaException(
                "La nueva fecha debe ser posterior a la última vigencia registrada."
        ));

        mockMvc.perform(post("/api/tarifas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(
                        "La nueva fecha debe ser posterior a la última vigencia registrada."
                ));

        verify(tarifaAdministracionService)
                .crear(any(CrearTarifasRequest.class));
    }

    @Test
    @WithMockUser(username = "12345678", authorities = "ROLE_CHOFER")
    void noDebePermitirAUnChoferAccederATarifas() throws Exception {

        mockMvc.perform(get("/api/tarifas"))
                .andExpect(status().isForbidden());

        verify(tarifaAdministracionService, never()).listarTodas();
    }

    @Test
    void noDebePermitirListarTarifasSinAutenticacion() throws Exception {

        mockMvc.perform(get("/api/tarifas"))
                .andExpect(status().isUnauthorized());

        verify(tarifaAdministracionService, never()).listarTodas();
    }

    @Test
    void noDebePermitirCrearTarifasSinAutenticacion() throws Exception {

        mockMvc.perform(post("/api/tarifas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "fechaDesde": "2027-01-01",
                                    "diurna": {
                                        "bajadaBandera": 1500,
                                        "valorFicha": 150
                                    },
                                    "nocturna": {
                                        "bajadaBandera": 1800,
                                        "valorFicha": 180
                                    }
                                }
                                """))
                .andExpect(status().isUnauthorized());

        verify(tarifaAdministracionService, never())
                .crear(any(CrearTarifasRequest.class));
    }

    @Test
    @WithMockUser(username = "auditor", authorities = "ROLE_AUDITOR_AMT")
    void debePermitirAUnAuditorListarTarifas() throws Exception {

        TarifaDTO diurna = new TarifaDTO(
                1L,
                TipoTarifa.DIURNA,
                BigDecimal.valueOf(1176),
                BigDecimal.valueOf(118),
                LocalDate.of(2026, 10, 1),
                null
        );

        TarifaDTO nocturna = new TarifaDTO(
                2L,
                TipoTarifa.NOCTURNA,
                BigDecimal.valueOf(1411),
                BigDecimal.valueOf(142),
                LocalDate.of(2026, 10, 1),
                null
        );

        when(tarifaAdministracionService.listarTodas())
                .thenReturn(List.of(diurna, nocturna));

        mockMvc.perform(get("/api/tarifas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].tipo").value("DIURNA"))
                .andExpect(jsonPath("$[1].tipo").value("NOCTURNA"));

        verify(tarifaAdministracionService).listarTodas();
    }

    @Test
    @WithMockUser(username = "auditor", authorities = "ROLE_AUDITOR_AMT")
    void noDebePermitirAUnAuditorCrearTarifas() throws Exception {

        mockMvc.perform(post("/api/tarifas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "fechaDesde": "2027-01-01",
                                    "diurna": {
                                        "bajadaBandera": 1500,
                                        "valorFicha": 150
                                    },
                                    "nocturna": {
                                        "bajadaBandera": 1800,
                                        "valorFicha": 180
                                    }
                                }
                                """))
                .andExpect(status().isForbidden());

        verify(tarifaAdministracionService, never())
                .crear(any(CrearTarifasRequest.class));
    }
}
