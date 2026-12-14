package com.unsa.taxis.controller;

import com.unsa.taxis.dto.ViajeResponse;
import com.unsa.taxis.exception.ViajeNoEncontradoException;
import com.unsa.taxis.service.ViajeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.unsa.taxis.dto.CrearViajeRequest;
import com.unsa.taxis.exception.TokenSolicitudViajeInvalidoException;
import org.springframework.http.MediaType;

import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.unsa.taxis.config.SecurityConfig;
import org.springframework.context.annotation.Import;

import org.springframework.security.test.context.support.WithMockUser;

import com.unsa.taxis.dto.CrearViajeResponse;

import com.unsa.taxis.dto.SeguimientoViajeResponse;
import com.unsa.taxis.model.EstadoViaje;
import com.unsa.taxis.service.SeguimientoViajeService;
import com.unsa.taxis.exception.SeguimientoViajeNoDisponibleException;

@WebMvcTest(ViajeController.class)
@Import(SecurityConfig.class)
class ViajeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ViajeService viajeService;

    @MockitoBean
    private SeguimientoViajeService seguimientoViajeService;

    @Test
    @WithMockUser(username = "admin", authorities = "ROLE_ADMIN")
    void debeRetornar404CuandoNoExisteElViaje() throws Exception {

         when(viajeService.buscarPorId(
                org.mockito.ArgumentMatchers.eq(999L),
                any(org.springframework.security.core.Authentication.class)
        )).thenThrow(new ViajeNoEncontradoException(999L));

        mockMvc.perform(get("/api/viajes/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(
                        "No se encontró el viaje con id: 999"
                ));
    }

    @Test
    @WithMockUser(username = "12345678", authorities = "ROLE_CHOFER")
    void debeIniciarViajeCorrectamente() throws Exception {

        mockMvc.perform(put("/api/viajes/1/iniciar"))
                .andExpect(status().isNoContent());

        verify(viajeService).iniciarViaje(
                org.mockito.ArgumentMatchers.eq(1L),
                any(org.springframework.security.core.Authentication.class)
        );
    }

    @Test
    @WithMockUser(username = "12345678", authorities = "ROLE_CHOFER")
    void debeFinalizarViajeCorrectamente() throws Exception {

        mockMvc.perform(put("/api/viajes/1/finalizar"))
                .andExpect(status().isNoContent());

        verify(viajeService).finalizarViaje(
                org.mockito.ArgumentMatchers.eq(1L),
                any(org.springframework.security.core.Authentication.class)
        );
    }

    
    @Test
    void debeRetornar400CuandoElTokenEsInvalido() throws Exception {

        CrearViajeRequest request = CrearViajeRequest.builder()
                .token("tokenInvalido")
                .nombreCliente("Juan")
                .direccionOrigen("Av. Belgrano 1234, Salta")
                .latitudOrigen(-24.7885)
                .longitudOrigen(-65.4100)
                .direccionDestino("Plaza 9 de Julio, Salta")
                .latitudDestino(-24.7875)
                .longitudDestino(-65.4105)
                .build();

        when(viajeService.crearViaje(any(CrearViajeRequest.class)))
                .thenThrow(new TokenSolicitudViajeInvalidoException());

        mockMvc.perform(post("/api/viajes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(
                        "El enlace de solicitud de viaje es inválido, venció o ya fue utilizado"
                ));
     }
     
     @Test
     void debeRetornar400CuandoFaltaElToken() throws Exception {
        
        String requestSinToken = """
            {
                "nombreCliente": "Juan",
                "direccionOrigen": "Av. Belgrano 1234, Salta",
                "latitudOrigen": -24.7885,
                "longitudOrigen": -65.4100,
                "direccionDestino": "Plaza 9 de Julio, Salta",
                "latitudDestino": -24.7875,
                "longitudDestino": -65.4105
            }
            """;

        mockMvc.perform(post("/api/viajes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestSinToken))
                .andExpect(status().isBadRequest());

        verify(viajeService, org.mockito.Mockito.never())
                .crearViaje(any(CrearViajeRequest.class));
      }
      
     @Test
     void debeCrearViajeCorrectamente() throws Exception {

        CrearViajeRequest request = CrearViajeRequest.builder()
                .token("tokenValido")
                .nombreCliente("Juan")
                .direccionOrigen("Av. Belgrano 1234, Salta")
                .latitudOrigen(-24.7885)
                .longitudOrigen(-65.4100)
                .direccionDestino("Plaza 9 de Julio, Salta")
                .latitudDestino(-24.7875)
                .longitudDestino(-65.4105)
                .build();

        CrearViajeResponse respuesta = CrearViajeResponse.builder()
                .id(1L)
                .clienteNombre("Juan")
                .direccionOrigen("Av. Belgrano 1234, Salta")
                .direccionDestino("Plaza 9 de Julio, Salta")
                .estado(com.unsa.taxis.model.EstadoViaje.SOLICITADO)
                .tipoTarifa(com.unsa.taxis.model.TipoTarifa.NOCTURNA)
                .costoEstimado(new java.math.BigDecimal("1176.00"))
                .tokenSeguimiento("tokenSeguimientoPrueba")
                .build();

        when(viajeService.crearViaje(any(CrearViajeRequest.class)))
                .thenReturn(respuesta);

        mockMvc.perform(post("/api/viajes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.clienteNombre").value("Juan"))
                .andExpect(jsonPath("$.estado").value("SOLICITADO"))
                .andExpect(jsonPath("$.direccionDestino")
                        .value("Plaza 9 de Julio, Salta"))
                .andExpect(jsonPath("$.tokenSeguimiento")
                        .value("tokenSeguimientoPrueba"));
       }

       @Test
       void debeConsultarSeguimientoSinAutenticacion() throws Exception {

                String token = "tokenSeguimientoPrueba";

                SeguimientoViajeResponse respuesta = SeguimientoViajeResponse.builder()
                        .estado(EstadoViaje.SOLICITADO)
                        .build();

                when(seguimientoViajeService.consultarSeguimiento(token))
                        .thenReturn(respuesta);

                mockMvc.perform(get("/api/viajes/seguimiento")
                                .header("X-Token-Seguimiento", token))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.estado").value("SOLICITADO"));

                verify(seguimientoViajeService).consultarSeguimiento(token);
        }

        @Test
        void debeRetornar404CuandoElSeguimientoNoEstaDisponible() throws Exception {

                String token = "tokenInvalido";

                when(seguimientoViajeService.consultarSeguimiento(token))
                        .thenThrow(new SeguimientoViajeNoDisponibleException());

                mockMvc.perform(get("/api/viajes/seguimiento")
                                .header("X-Token-Seguimiento", token))
                        .andExpect(status().isNotFound())
                        .andExpect(jsonPath("$.message").value(
                                "El seguimiento de este viaje no está disponible"
                        ));
        }

        @Test
        void debeRechazarConsultaDeViajeSinAutenticacion() throws Exception {

                mockMvc.perform(get("/api/viajes/1"))
                        .andExpect(status().isUnauthorized());
        }

    @Test
    @WithMockUser(username = "auditor", authorities = "ROLE_AUDITOR_AMT")
    void auditorPuedeConsultarListadoGeneralDeViajes() throws Exception {

        ViajeResponse viaje = ViajeResponse.builder()
                .id(1L)
                .clienteNombre("Juan")
                .estado(EstadoViaje.SOLICITADO)
                .build();

        when(viajeService.listarTodos())
                .thenReturn(java.util.List.of(viaje));

        mockMvc.perform(get("/api/viajes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].clienteNombre").value("Juan"));

        verify(viajeService).listarTodos();
    }

    @Test
    @WithMockUser(username = "auditor", authorities = "ROLE_AUDITOR_AMT")
    void auditorPuedeConsultarDetalleDeUnViaje() throws Exception {

        ViajeResponse viaje = ViajeResponse.builder()
                .id(1L)
                .clienteNombre("Juan")
                .estado(EstadoViaje.SOLICITADO)
                .build();

        when(viajeService.buscarPorId(
                org.mockito.ArgumentMatchers.eq(1L),
                any(org.springframework.security.core.Authentication.class)
        )).thenReturn(viaje);

        mockMvc.perform(get("/api/viajes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.clienteNombre").value("Juan"));

        verify(viajeService).buscarPorId(
                org.mockito.ArgumentMatchers.eq(1L),
                any(org.springframework.security.core.Authentication.class)
        );
    }

    @Test
    @WithMockUser(username = "auditor", authorities = "ROLE_AUDITOR_AMT")
    void auditorNoPuedeIniciarViaje() throws Exception {

        mockMvc.perform(put("/api/viajes/1/iniciar"))
                .andExpect(status().isForbidden());

        verify(viajeService, org.mockito.Mockito.never())
                .iniciarViaje(
                        org.mockito.ArgumentMatchers.eq(1L),
                        any(org.springframework.security.core.Authentication.class)
                );
    }

    @Test
    @WithMockUser(username = "auditor", authorities = "ROLE_AUDITOR_AMT")
    void auditorNoPuedeFinalizarViaje() throws Exception {

        mockMvc.perform(put("/api/viajes/1/finalizar"))
                .andExpect(status().isForbidden());

        verify(viajeService, org.mockito.Mockito.never())
                .finalizarViaje(
                        org.mockito.ArgumentMatchers.eq(1L),
                        any(org.springframework.security.core.Authentication.class)
                );
    }
}