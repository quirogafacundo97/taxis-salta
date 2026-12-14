package com.unsa.taxis.service;

import com.unsa.taxis.exception.OfertaNoDisponibleException;
import com.unsa.taxis.exception.OfertaNoEncontradaException;
import com.unsa.taxis.exception.AccesoNoAutorizadoException;
import com.unsa.taxis.model.*;
import com.unsa.taxis.repository.AsignacionChoferVehiculoRepository;
import com.unsa.taxis.repository.OfertaViajeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import com.unsa.taxis.event.OfertaRechazadaEvent;
import com.unsa.taxis.event.OfertaVencidaEvent;

import com.unsa.taxis.repository.ChoferRepository;
import com.unsa.taxis.repository.ViajeRepository;
import jakarta.persistence.EntityManager;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class OfertaViajeServiceTest {

    @Mock
    private OfertaViajeRepository ofertaViajeRepository;

    @Mock
    private ChoferService choferService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private ChoferRepository choferRepository;

    @Mock
    private ViajeRepository viajeRepository;

    @Mock
    private AsignacionChoferVehiculoRepository asignacionRepository;

    @Mock
    private EntityManager entityManager;

    private OfertaViajeService ofertaViajeService;

    private Viaje viaje;
    private Chofer chofer;
    private Chofer otroChofer;
    private Vehiculo vehiculo;

    @BeforeEach
    void setUp() {

        ofertaViajeService = new OfertaViajeService(
                ofertaViajeRepository,
                choferService,
                eventPublisher,
                choferRepository,
                viajeRepository,
                asignacionRepository
        );

        ReflectionTestUtils.setField(
                ofertaViajeService,
                "entityManager",
                entityManager
        );

        chofer = Chofer.builder()
                .id(1L)
                .nombre("Juan")
                .apellido("Pérez")
                .dni("30111222")
                .telefonoContacto("3875551111")
                .habilitadoAmt(true)
                .estado(EstadoChofer.LIBRE)
                .latitud(-24.7885)
                .longitud(-65.4100)
                .build();

        otroChofer = Chofer.builder()
                .id(2L)
                .nombre("Carlos")
                .apellido("Gómez")
                .dni("30222333")
                .telefonoContacto("3875552222")
                .habilitadoAmt(true)
                .estado(EstadoChofer.LIBRE)
                .latitud(-24.7890)
                .longitud(-65.4110)
                .build();

        vehiculo = Vehiculo.builder()
                .id(1L)
                .patente("ABC123")
                .licencia("LIC001")
                .marca("Toyota")
                .modelo("Etios")
                .anio(2020)
                .nroRelojFullmar("RELOJ001")
                .build();

        viaje = Viaje.builder()
                .id(100L)
                .estado(EstadoViaje.SOLICITADO)
                .chofer(null)
                .build();
    }

    private void configurarBloqueos(OfertaViaje oferta) {
        when(viajeRepository.buscarPorIdConBloqueo(viaje.getId()))
                .thenReturn(Optional.of(viaje));

        when(choferRepository.buscarPorIdConBloqueo(
                oferta.getChofer().getId()))
                .thenReturn(Optional.of(oferta.getChofer()));

        when(ofertaViajeRepository.buscarPorIdConBloqueo(oferta.getId()))
                .thenReturn(Optional.of(oferta));
    }

    @Test
    void debeCrearOfertaPendienteConFechaDeExpiracion() {

        when(ofertaViajeRepository.save(any(OfertaViaje.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OffsetDateTime antes = OffsetDateTime.now();

        when(viajeRepository.buscarPorIdConBloqueo(viaje.getId()))
                .thenReturn(Optional.of(viaje));

        OfertaViaje oferta =
                ofertaViajeService.crearOferta(viaje, chofer);

        OffsetDateTime despues = OffsetDateTime.now();

        assertNotNull(oferta);
        assertEquals(viaje, oferta.getViaje());
        assertEquals(chofer, oferta.getChofer());
        assertEquals(EstadoOferta.PENDIENTE, oferta.getEstado());
        assertNotNull(oferta.getFechaExpiracion());

        assertTrue(!oferta.getFechaExpiracion().isBefore(
                antes.plusSeconds(180)
        ));

        assertTrue(!oferta.getFechaExpiracion().isAfter(
                despues.plusSeconds(180)
        ));

        verify(ofertaViajeRepository).save(oferta);

        verify(viajeRepository).buscarPorIdConBloqueo(viaje.getId());
    }

    @Test
    void noDebeCrearOfertaParaUnViajeCancelado() {

        viaje.setEstado(EstadoViaje.CANCELADO);

        when(viajeRepository.buscarPorIdConBloqueo(viaje.getId()))
                .thenReturn(Optional.of(viaje));

        assertThrows(
                OfertaNoDisponibleException.class,
                () -> ofertaViajeService.crearOferta(viaje, chofer)
        );

        verify(ofertaViajeRepository, never())
                .save(any(OfertaViaje.class));
    }

    @Test
    void debeAceptarOfertaYAsignarChoferAlViaje() {

        OfertaViaje oferta = OfertaViaje.builder()
                .id(1L)
                .viaje(viaje)
                .chofer(chofer)
                .estado(EstadoOferta.PENDIENTE)
                .fechaEnvio(OffsetDateTime.now())
                .fechaExpiracion(OffsetDateTime.now().plusSeconds(10))
                .build();

        when(ofertaViajeRepository.findById(1L))
                .thenReturn(Optional.of(oferta));

        AsignacionChoferVehiculo asignacion = AsignacionChoferVehiculo.builder()
                .chofer(chofer)
                .vehiculo(vehiculo)
                .fechaInicio(OffsetDateTime.now())
                .build();

        when(asignacionRepository.findByChoferAndFechaFinIsNull(chofer))
                .thenReturn(Optional.of(asignacion));

        configurarBloqueos(oferta);

        when(ofertaViajeRepository.findByViajeIdAndEstado(
                viaje.getId(),
                EstadoOferta.PENDIENTE
        )).thenReturn(List.of(oferta));

        ofertaViajeService.aceptarOferta(1L, 1L);

        assertEquals(EstadoOferta.ACEPTADA, oferta.getEstado());
        assertEquals(EstadoViaje.ACEPTADO, viaje.getEstado());
        assertEquals(chofer, viaje.getChofer());
        assertEquals(vehiculo, viaje.getVehiculo());

        verify(ofertaViajeRepository).findById(1L);

        verify(choferRepository).save(chofer);

        verify(ofertaViajeRepository).findByViajeIdAndEstado(
                viaje.getId(),
                EstadoOferta.PENDIENTE
        );

        verify(ofertaViajeRepository, atLeastOnce())
                .save(oferta);
    }

    @Test
    void noDebeAceptarOfertaSiElChoferEstaInactivo() {

        chofer.setActivo(false);

        OfertaViaje oferta = OfertaViaje.builder()
                .id(1L)
                .viaje(viaje)
                .chofer(chofer)
                .estado(EstadoOferta.PENDIENTE)
                .fechaEnvio(OffsetDateTime.now())
                .fechaExpiracion(OffsetDateTime.now().plusSeconds(10))
                .build();

        when(ofertaViajeRepository.findById(1L))
                .thenReturn(Optional.of(oferta));

        configurarBloqueos(oferta);

        OfertaNoDisponibleException excepcion = assertThrows(
                OfertaNoDisponibleException.class,
                () -> ofertaViajeService.aceptarOferta(1L, 1L)
        );

        assertEquals(
                "El chofer está inactivo y no puede aceptar ofertas",
                excepcion.getMessage()
        );

        assertEquals(EstadoOferta.PENDIENTE, oferta.getEstado());
        assertEquals(EstadoViaje.SOLICITADO, viaje.getEstado());
        assertNull(viaje.getChofer());
        assertNull(viaje.getVehiculo());
        assertEquals(EstadoChofer.LIBRE, chofer.getEstado());

        verify(asignacionRepository, never())
                .findByChoferAndFechaFinIsNull(chofer);

        verify(choferRepository, never()).save(any(Chofer.class));

        verify(ofertaViajeRepository, never())
                .save(any(OfertaViaje.class));
    }

    @Test
    void alAceptarUnaOfertaDebeCancelarLasDemasOfertasPendientes() {

        OfertaViaje ofertaAceptada = OfertaViaje.builder()
                .id(1L)
                .viaje(viaje)
                .chofer(chofer)
                .estado(EstadoOferta.PENDIENTE)
                .fechaEnvio(OffsetDateTime.now())
                .fechaExpiracion(OffsetDateTime.now().plusSeconds(10))
                .build();

        OfertaViaje otraOferta = OfertaViaje.builder()
                .id(2L)
                .viaje(viaje)
                .chofer(otroChofer)
                .estado(EstadoOferta.PENDIENTE)
                .fechaEnvio(OffsetDateTime.now())
                .fechaExpiracion(OffsetDateTime.now().plusSeconds(10))
                .build();

        when(ofertaViajeRepository.findById(1L))
                .thenReturn(Optional.of(ofertaAceptada));

        AsignacionChoferVehiculo asignacion = AsignacionChoferVehiculo.builder()
                .chofer(chofer)
                .vehiculo(vehiculo)
                .fechaInicio(OffsetDateTime.now())
                .build();

        when(asignacionRepository.findByChoferAndFechaFinIsNull(chofer))
                .thenReturn(Optional.of(asignacion));

        configurarBloqueos(ofertaAceptada);

        when(ofertaViajeRepository.findByViajeIdAndEstado(
                viaje.getId(),
                EstadoOferta.PENDIENTE
        )).thenReturn(List.of(
                otraOferta
        ));

        ofertaViajeService.aceptarOferta(1L, 1L);

        assertEquals(
                EstadoOferta.ACEPTADA,
                ofertaAceptada.getEstado()
        );

        assertEquals(
                EstadoOferta.CANCELADA,
                otraOferta.getEstado()
        );

        assertEquals(chofer, viaje.getChofer());
        assertEquals(vehiculo, viaje.getVehiculo());
        assertEquals(EstadoViaje.ACEPTADO, viaje.getEstado());

        verify(choferRepository).save(chofer);

        verify(ofertaViajeRepository).save(ofertaAceptada);
        verify(ofertaViajeRepository).save(otraOferta);
    }

    @Test
    void noDebeAceptarOfertaSiElChoferNoTieneVehiculoAsignado() {

        OfertaViaje oferta = OfertaViaje.builder()
                .id(1L)
                .viaje(viaje)
                .chofer(chofer)
                .estado(EstadoOferta.PENDIENTE)
                .fechaEnvio(OffsetDateTime.now())
                .fechaExpiracion(OffsetDateTime.now().plusSeconds(10))
                .build();

        when(ofertaViajeRepository.findById(1L))
                .thenReturn(Optional.of(oferta));

        configurarBloqueos(oferta);

        when(asignacionRepository.findByChoferAndFechaFinIsNull(chofer))
                .thenReturn(Optional.empty());

        assertThrows(
                OfertaNoDisponibleException.class,
                () -> ofertaViajeService.aceptarOferta(1L, 1L)
        );

        assertEquals(EstadoOferta.PENDIENTE, oferta.getEstado());

        assertNull(viaje.getChofer());
        assertNull(viaje.getVehiculo());

        assertEquals(EstadoViaje.SOLICITADO, viaje.getEstado());

        assertEquals(EstadoChofer.LIBRE, chofer.getEstado());

        verify(ofertaViajeRepository, never())
                .save(any(OfertaViaje.class));
    }

    @Test
    void noDebeAceptarUnaOfertaRechazada() {

        OfertaViaje oferta = OfertaViaje.builder()
                .id(1L)
                .viaje(viaje)
                .chofer(chofer)
                .estado(EstadoOferta.RECHAZADA)
                .fechaEnvio(OffsetDateTime.now())
                .fechaExpiracion(OffsetDateTime.now().plusSeconds(10))
                .build();

        when(ofertaViajeRepository.findById(1L))
                .thenReturn(Optional.of(oferta));

        configurarBloqueos(oferta);

        assertThrows(
                OfertaNoDisponibleException.class,
                () -> ofertaViajeService.aceptarOferta(1L, 1L)
        );

        assertEquals(
                EstadoOferta.RECHAZADA,
                oferta.getEstado()
        );

        assertNull(viaje.getChofer());

        assertEquals(
                EstadoViaje.SOLICITADO,
                viaje.getEstado()
        );

        verify(ofertaViajeRepository, never())
                .save(any(OfertaViaje.class));
    }

    @Test
    void noDebeAceptarUnaOfertaVencida() {

        OfertaViaje oferta = OfertaViaje.builder()
                .id(1L)
                .viaje(viaje)
                .chofer(chofer)
                .estado(EstadoOferta.PENDIENTE)
                .fechaEnvio(OffsetDateTime.now().minusSeconds(20))
                .fechaExpiracion(OffsetDateTime.now().minusSeconds(10))
                .build();

        when(ofertaViajeRepository.findById(1L))
                .thenReturn(Optional.of(oferta));

        configurarBloqueos(oferta);

        assertThrows(
                OfertaNoDisponibleException.class,
                () -> ofertaViajeService.aceptarOferta(1L, 1L)
        );

        assertEquals(
                EstadoOferta.VENCIDA,
                oferta.getEstado()
        );

        assertNull(viaje.getChofer());

        assertEquals(
                EstadoViaje.SOLICITADO,
                viaje.getEstado()
        );

        verify(ofertaViajeRepository).save(oferta);
    }

    @Test
    void noDebeAceptarOfertaDeUnViajeYaAceptado() {

        Chofer choferAsignado = Chofer.builder()
                .id(3L)
                .nombre("Pedro")
                .apellido("Test")
                .build();

        viaje.setChofer(choferAsignado);
        viaje.setEstado(EstadoViaje.ACEPTADO);

        OfertaViaje oferta = OfertaViaje.builder()
                .id(1L)
                .viaje(viaje)
                .chofer(chofer)
                .estado(EstadoOferta.PENDIENTE)
                .fechaEnvio(OffsetDateTime.now())
                .fechaExpiracion(OffsetDateTime.now().plusSeconds(10))
                .build();

        when(ofertaViajeRepository.findById(1L))
                .thenReturn(Optional.of(oferta));

        configurarBloqueos(oferta);

        assertThrows(
                OfertaNoDisponibleException.class,
                () -> ofertaViajeService.aceptarOferta(1L, 1L)
        );

        assertEquals(
                EstadoOferta.PENDIENTE,
                oferta.getEstado()
        );

        assertEquals(
                choferAsignado,
                viaje.getChofer()
        );

        verify(ofertaViajeRepository, never())
                .save(any(OfertaViaje.class));
    }

    @Test
    void noDebeAceptarOfertaDeUnViajeCancelado() {

        viaje.setEstado(EstadoViaje.CANCELADO);

        OfertaViaje oferta = OfertaViaje.builder()
                .id(1L)
                .viaje(viaje)
                .chofer(chofer)
                .estado(EstadoOferta.PENDIENTE)
                .fechaEnvio(OffsetDateTime.now())
                .fechaExpiracion(OffsetDateTime.now().plusSeconds(10))
                .build();

        when(ofertaViajeRepository.findById(1L))
                .thenReturn(Optional.of(oferta));

        configurarBloqueos(oferta);

        assertThrows(
                OfertaNoDisponibleException.class,
                () -> ofertaViajeService.aceptarOferta(1L, 1L)
        );

        assertEquals(
                EstadoOferta.PENDIENTE,
                oferta.getEstado()
        );

        assertEquals(
                EstadoViaje.CANCELADO,
                viaje.getEstado()
        );

        assertNull(viaje.getChofer());

        verify(ofertaViajeRepository, never())
                .save(any(OfertaViaje.class));
    }

    @Test
    void debeRechazarOfertaPendiente() {

        OfertaViaje oferta = OfertaViaje.builder()
                .id(1L)
                .viaje(viaje)
                .chofer(chofer)
                .estado(EstadoOferta.PENDIENTE)
                .fechaEnvio(OffsetDateTime.now())
                .fechaExpiracion(OffsetDateTime.now().plusSeconds(10))
                .build();

        when(ofertaViajeRepository.buscarPorIdConBloqueo(1L))
                .thenReturn(Optional.of(oferta));

        ofertaViajeService.rechazarOferta(1L, 1L);

        assertEquals(
                EstadoOferta.RECHAZADA,
                oferta.getEstado()
        );

        verify(ofertaViajeRepository).save(oferta);

        verify(eventPublisher).publishEvent(
                new OfertaRechazadaEvent(oferta.getId())
        );
    }

    @Test
    void noDebeRechazarUnaOfertaCancelada() {

        OfertaViaje oferta = OfertaViaje.builder()
                .id(1L)
                .viaje(viaje)
                .chofer(chofer)
                .estado(EstadoOferta.CANCELADA)
                .fechaEnvio(OffsetDateTime.now())
                .fechaExpiracion(OffsetDateTime.now().plusSeconds(10))
                .build();

        when(ofertaViajeRepository.buscarPorIdConBloqueo(1L))
                .thenReturn(Optional.of(oferta));

        assertThrows(
                OfertaNoDisponibleException.class,
                () -> ofertaViajeService.rechazarOferta(1L, 1L)
        );

        assertEquals(
                EstadoOferta.CANCELADA,
                oferta.getEstado()
        );

        verify(ofertaViajeRepository, never())
                .save(any(OfertaViaje.class));
    }

    @Test
    void noDebeRechazarUnaOfertaVencida()  {
        OfertaViaje oferta = OfertaViaje.builder()
                .id(1L)
                .viaje(viaje)
                .chofer(chofer)
                .estado(EstadoOferta.PENDIENTE)
                .fechaEnvio(OffsetDateTime.now().minusSeconds(20))
                .fechaExpiracion(OffsetDateTime.now().minusSeconds(10))
                .build();

        when(ofertaViajeRepository.buscarPorIdConBloqueo(1L))
                .thenReturn(Optional.of(oferta));

        assertThrows(
                OfertaNoDisponibleException.class,
                () -> ofertaViajeService.rechazarOferta(1L, 1L)
        );

        assertEquals(
                EstadoOferta.VENCIDA,
                oferta.getEstado()
        );

        verify(ofertaViajeRepository)
                .save(oferta);

        verify(eventPublisher).publishEvent(
                new OfertaVencidaEvent(oferta.getId())
        );
    }

    @Test
    void debeVencerUnaOfertaExpirada() {

        OfertaViaje oferta = OfertaViaje.builder()
                .id(1L)
                .viaje(viaje)
                .chofer(chofer)
                .estado(EstadoOferta.PENDIENTE)
                .fechaEnvio(OffsetDateTime.now().minusSeconds(20))
                .fechaExpiracion(OffsetDateTime.now().minusSeconds(10))
                .build();

        when(ofertaViajeRepository.buscarPorIdConBloqueo(1L))
                .thenReturn(Optional.of(oferta));

        ofertaViajeService.vencerOferta(1L);

        assertEquals(
                EstadoOferta.VENCIDA,
                oferta.getEstado()
        );

        verify(ofertaViajeRepository).save(oferta);

        verify(eventPublisher).publishEvent(
                new OfertaVencidaEvent(oferta.getId())
        );
    }

    @Test
    void noDebeVencerUnaOfertaQueTodaviaEstaVigente() {

        OfertaViaje oferta = OfertaViaje.builder()
                .id(1L)
                .viaje(viaje)
                .chofer(chofer)
                .estado(EstadoOferta.PENDIENTE)
                .fechaEnvio(OffsetDateTime.now())
                .fechaExpiracion(OffsetDateTime.now().plusSeconds(10))
                .build();

        when(ofertaViajeRepository.buscarPorIdConBloqueo(1L))
                .thenReturn(Optional.of(oferta));

        assertThrows(
                OfertaNoDisponibleException.class,
                () -> ofertaViajeService.vencerOferta(1L)
        );

        assertEquals(
                EstadoOferta.PENDIENTE,
                oferta.getEstado()
        );

        verify(ofertaViajeRepository, never())
                .save(any(OfertaViaje.class));
    }

    @Test
    void debeLanzarExcepcionSiLaOfertaNoExiste() {

        when(ofertaViajeRepository.findById(999L))
                .thenReturn(Optional.empty());

        OfertaNoEncontradaException excepcion =
                assertThrows(
                        OfertaNoEncontradaException.class,
                        () -> ofertaViajeService.aceptarOferta(999L, 1L)
                );

        assertEquals(
                "No se encontró la oferta con id: 999",
                excepcion.getMessage()
        );

        verify(ofertaViajeRepository)
                .findById(999L);
    }

    @Test
    void debeListarOfertasExpiradas() {

        OfertaViaje ofertaExpirada = OfertaViaje.builder()
                .id(1L)
                .viaje(viaje)
                .chofer(chofer)
                .estado(EstadoOferta.PENDIENTE)
                .fechaExpiracion(
                        OffsetDateTime.now().minusSeconds(10)
                )
                .build();

        when(ofertaViajeRepository
                .findByEstadoAndFechaExpiracionLessThanEqual(
                        eq(EstadoOferta.PENDIENTE),
                        any(OffsetDateTime.class)
                ))
                .thenReturn(List.of(ofertaExpirada));

        List<OfertaViaje> resultado =
                ofertaViajeService.listarOfertasExpiradas();

        assertEquals(1, resultado.size());
        assertEquals(ofertaExpirada, resultado.get(0));

        verify(ofertaViajeRepository)
                .findByEstadoAndFechaExpiracionLessThanEqual(
                        eq(EstadoOferta.PENDIENTE),
                        any(OffsetDateTime.class)
                );
    }

    @Test
    void noDebePermitirAceptarOfertaDeOtroChofer() {

        OfertaViaje oferta = OfertaViaje.builder()
                .id(1L)
                .viaje(viaje)
                .chofer(chofer)
                .estado(EstadoOferta.PENDIENTE)
                .fechaEnvio(OffsetDateTime.now())
                .fechaExpiracion(OffsetDateTime.now().plusSeconds(10))
                .build();

        when(ofertaViajeRepository.findById(1L))
                .thenReturn(Optional.of(oferta));

        configurarBloqueos(oferta);

        assertThrows(
                AccesoNoAutorizadoException.class,
                () -> ofertaViajeService.aceptarOferta(1L, otroChofer.getId())
        );

        assertEquals(EstadoOferta.PENDIENTE, oferta.getEstado());
        assertEquals(EstadoViaje.SOLICITADO, viaje.getEstado());
        assertNull(viaje.getChofer());

        verify(asignacionRepository, never())
                .findByChoferAndFechaFinIsNull(any(Chofer.class));

        verify(choferRepository, never()).save(any(Chofer.class));

        verify(ofertaViajeRepository, never())
                .save(any(OfertaViaje.class));
    }

    @Test
    void noDebePermitirRechazarOfertaDeOtroChofer() {

        OfertaViaje oferta = OfertaViaje.builder()
                .id(1L)
                .viaje(viaje)
                .chofer(chofer)
                .estado(EstadoOferta.PENDIENTE)
                .fechaEnvio(OffsetDateTime.now())
                .fechaExpiracion(OffsetDateTime.now().plusSeconds(10))
                .build();

        when(ofertaViajeRepository.buscarPorIdConBloqueo(1L))
                .thenReturn(Optional.of(oferta));

        assertThrows(
                AccesoNoAutorizadoException.class,
                () -> ofertaViajeService.rechazarOferta(1L, otroChofer.getId())
        );

        assertEquals(EstadoOferta.PENDIENTE, oferta.getEstado());

        verify(ofertaViajeRepository, never())
                .save(any(OfertaViaje.class));

        verify(eventPublisher, never())
                .publishEvent(any());
    }
}