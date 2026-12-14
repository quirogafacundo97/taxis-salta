package com.unsa.taxis.service;

import com.unsa.taxis.dto.AsignacionChoferVehiculoDTO;
import com.unsa.taxis.dto.CrearAsignacionRequest;
import com.unsa.taxis.exception.AsignacionNoEncontradaException;
import com.unsa.taxis.exception.ConflictoAsignacionException;
import com.unsa.taxis.model.AsignacionChoferVehiculo;
import com.unsa.taxis.model.Chofer;
import com.unsa.taxis.model.EstadoChofer;
import com.unsa.taxis.model.Vehiculo;
import com.unsa.taxis.repository.AsignacionChoferVehiculoRepository;
import com.unsa.taxis.repository.ChoferRepository;
import com.unsa.taxis.repository.VehiculoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AsignacionChoferVehiculoServiceTest {

    @Mock
    private AsignacionChoferVehiculoRepository asignacionRepository;

    @Mock
    private ChoferRepository choferRepository;

    @Mock
    private VehiculoRepository vehiculoRepository;

    private AsignacionChoferVehiculoService asignacionService;

    @BeforeEach
    void setUp() {
        asignacionService = new AsignacionChoferVehiculoService(
                asignacionRepository,
                choferRepository,
                vehiculoRepository
        );
    }

    private Chofer crearChofer(EstadoChofer estado) {
        return Chofer.builder()
                .id(1L)
                .nombre("Juan")
                .apellido("Perez")
                .dni("30123456")
                .telefonoContacto("3874000000")
                .estado(estado)
                .build();
    }

    private Vehiculo crearVehiculo(Long id) {
        return Vehiculo.builder()
                .id(id)
                .patente(id == 1L ? "ABC123" : "XYZ789")
                .licencia(id == 1L ? "LIC-001" : "LIC-002")
                .marca("Toyota")
                .modelo("Etios")
                .anio(2020)
                .nroRelojFullmar(id == 1L ? "FULL-001" : "FULL-002")
                .build();
    }

    private AsignacionChoferVehiculo crearAsignacion(
            Long id,
            Chofer chofer,
            Vehiculo vehiculo,
            OffsetDateTime fechaFin
    ) {
        return AsignacionChoferVehiculo.builder()
                .id(id)
                .chofer(chofer)
                .vehiculo(vehiculo)
                .fechaInicio(OffsetDateTime.now().minusDays(5))
                .fechaFin(fechaFin)
                .build();
    }

    private CrearAsignacionRequest crearRequest(Long choferId, Long vehiculoId) {
        CrearAsignacionRequest request = new CrearAsignacionRequest();
        request.setChoferId(choferId);
        request.setVehiculoId(vehiculoId);
        return request;
    }

    @Test
    void debeAsignarVehiculoAChoferDesconectado() {
        Chofer chofer = crearChofer(EstadoChofer.DESCONECTADO);
        Vehiculo vehiculo = crearVehiculo(1L);

        when(choferRepository.buscarPorIdConBloqueo(1L))
                .thenReturn(Optional.of(chofer));
        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo));
        when(asignacionRepository.findByChoferAndFechaFinIsNull(chofer))
                .thenReturn(Optional.empty());
        when(asignacionRepository.findByVehiculoAndFechaFinIsNull(vehiculo))
                .thenReturn(Optional.empty());
        when(asignacionRepository.save(any(AsignacionChoferVehiculo.class)))
                .thenAnswer(invocation -> {
                    AsignacionChoferVehiculo guardada = invocation.getArgument(0);
                    guardada.setId(1L);
                    return guardada;
                });

        AsignacionChoferVehiculoDTO resultado =
                asignacionService.asignar(crearRequest(1L, 1L));

        assertEquals(1L, resultado.getChoferId());
        assertEquals(1L, resultado.getVehiculoId());
        assertEquals("ABC123", resultado.getVehiculoPatente());
        assertNotNull(resultado.getFechaInicio());
        assertNull(resultado.getFechaFin());

        verify(asignacionRepository).save(any(AsignacionChoferVehiculo.class));
    }

    @ParameterizedTest
    @EnumSource(value = EstadoChofer.class, names = {"LIBRE", "OCUPADO"})
    void noDebeAsignarVehiculoSiChoferNoEstaDesconectado(EstadoChofer estado) {
        Chofer chofer = crearChofer(estado);
        Vehiculo vehiculo = crearVehiculo(1L);

        when(choferRepository.buscarPorIdConBloqueo(1L))
                .thenReturn(Optional.of(chofer));
        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo));
        when(asignacionRepository.findByChoferAndFechaFinIsNull(chofer))
                .thenReturn(Optional.empty());

        assertThrows(
                ConflictoAsignacionException.class,
                () -> asignacionService.asignar(crearRequest(1L, 1L))
        );

        verify(asignacionRepository, never()).save(any());
        verify(asignacionRepository, never())
                .findByVehiculoAndFechaFinIsNull(any());
    }

    @Test
    void debeDevolverAsignacionActualSiChoferYaTieneEseVehiculo() {
        Chofer chofer = crearChofer(EstadoChofer.LIBRE);
        Vehiculo vehiculo = crearVehiculo(1L);

        AsignacionChoferVehiculo actual =
                crearAsignacion(1L, chofer, vehiculo, null);

        when(choferRepository.buscarPorIdConBloqueo(1L))
                .thenReturn(Optional.of(chofer));
        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo));
        when(asignacionRepository.findByChoferAndFechaFinIsNull(chofer))
                .thenReturn(Optional.of(actual));

        AsignacionChoferVehiculoDTO resultado =
                asignacionService.asignar(crearRequest(1L, 1L));

        assertEquals(1L, resultado.getId());
        assertEquals(1L, resultado.getVehiculoId());

        verify(asignacionRepository, never()).save(any());
        verify(asignacionRepository, never())
                .findByVehiculoAndFechaFinIsNull(any());
    }

    @Test
    void debeCambiarVehiculoConservandoHistorialAnterior() {
        Chofer chofer = crearChofer(EstadoChofer.DESCONECTADO);
        Vehiculo vehiculoAnterior = crearVehiculo(1L);
        Vehiculo vehiculoNuevo = crearVehiculo(2L);

        AsignacionChoferVehiculo anterior =
                crearAsignacion(1L, chofer, vehiculoAnterior, null);

        when(choferRepository.buscarPorIdConBloqueo(1L))
                .thenReturn(Optional.of(chofer));
        when(vehiculoRepository.findById(2L))
                .thenReturn(Optional.of(vehiculoNuevo));
        when(asignacionRepository.findByChoferAndFechaFinIsNull(chofer))
                .thenReturn(Optional.of(anterior));
        when(asignacionRepository.findByVehiculoAndFechaFinIsNull(vehiculoNuevo))
                .thenReturn(Optional.empty());
        when(asignacionRepository.save(any(AsignacionChoferVehiculo.class)))
                .thenAnswer(invocation -> {
                    AsignacionChoferVehiculo guardada = invocation.getArgument(0);
                    if (guardada.getId() == null) {
                        guardada.setId(2L);
                    }
                    return guardada;
                });

        AsignacionChoferVehiculoDTO resultado =
                asignacionService.asignar(crearRequest(1L, 2L));

        assertNotNull(anterior.getFechaFin());
        assertEquals(2L, resultado.getVehiculoId());
        assertEquals("XYZ789", resultado.getVehiculoPatente());
        assertNull(resultado.getFechaFin());

        verify(asignacionRepository, times(2))
                .save(any(AsignacionChoferVehiculo.class));
    }

    @Test
    void noDebeAsignarVehiculoQueYaEstaAsignado() {
        Chofer chofer = crearChofer(EstadoChofer.DESCONECTADO);
        Vehiculo vehiculo = crearVehiculo(1L);

        Chofer otroChofer = Chofer.builder()
                .id(2L)
                .nombre("Pedro")
                .apellido("Gomez")
                .dni("30987654")
                .telefonoContacto("3874111111")
                .estado(EstadoChofer.DESCONECTADO)
                .build();

        AsignacionChoferVehiculo asignacionExistente =
                crearAsignacion(2L, otroChofer, vehiculo, null);

        when(choferRepository.buscarPorIdConBloqueo(1L))
                .thenReturn(Optional.of(chofer));
        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo));
        when(asignacionRepository.findByChoferAndFechaFinIsNull(chofer))
                .thenReturn(Optional.empty());
        when(asignacionRepository.findByVehiculoAndFechaFinIsNull(vehiculo))
                .thenReturn(Optional.of(asignacionExistente));

        assertThrows(
                ConflictoAsignacionException.class,
                () -> asignacionService.asignar(crearRequest(1L, 1L))
        );

        verify(asignacionRepository, never()).save(any());
    }

    @Test
    void debeLiberarVehiculoSiChoferEstaDesconectado() {
        Chofer chofer = crearChofer(EstadoChofer.DESCONECTADO);
        Vehiculo vehiculo = crearVehiculo(1L);

        AsignacionChoferVehiculo asignacion =
                crearAsignacion(1L, chofer, vehiculo, null);

        when(asignacionRepository.findById(1L))
                .thenReturn(Optional.of(asignacion));
        when(choferRepository.buscarPorIdConBloqueo(1L))
                .thenReturn(Optional.of(chofer));
        when(asignacionRepository.save(asignacion))
                .thenReturn(asignacion);

        AsignacionChoferVehiculoDTO resultado =
                asignacionService.liberar(1L);

        assertEquals(1L, resultado.getId());
        assertNotNull(resultado.getFechaFin());

        verify(asignacionRepository).save(asignacion);
    }

    @ParameterizedTest
    @EnumSource(value = EstadoChofer.class, names = {"LIBRE", "OCUPADO"})
    void noDebeLiberarVehiculoSiChoferNoEstaDesconectado(EstadoChofer estado) {
        Chofer chofer = crearChofer(estado);
        Vehiculo vehiculo = crearVehiculo(1L);

        AsignacionChoferVehiculo asignacion =
                crearAsignacion(1L, chofer, vehiculo, null);

        when(asignacionRepository.findById(1L))
                .thenReturn(Optional.of(asignacion));
        when(choferRepository.buscarPorIdConBloqueo(1L))
                .thenReturn(Optional.of(chofer));

        assertThrows(
                ConflictoAsignacionException.class,
                () -> asignacionService.liberar(1L)
        );

        verify(asignacionRepository, never()).save(any());
    }

    @Test
    void noDebeLiberarAsignacionInexistente() {
        when(asignacionRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                AsignacionNoEncontradaException.class,
                () -> asignacionService.liberar(999L)
        );

        verifyNoInteractions(choferRepository);
        verify(asignacionRepository, never()).save(any());
    }

    @Test
    void noDebeLiberarAsignacionYaFinalizada() {
        Chofer chofer = crearChofer(EstadoChofer.DESCONECTADO);
        Vehiculo vehiculo = crearVehiculo(1L);

        AsignacionChoferVehiculo asignacion =
                crearAsignacion(1L, chofer, vehiculo, OffsetDateTime.now());

        when(asignacionRepository.findById(1L))
                .thenReturn(Optional.of(asignacion));
        when(choferRepository.buscarPorIdConBloqueo(1L))
                .thenReturn(Optional.of(chofer));

        assertThrows(
                ConflictoAsignacionException.class,
                () -> asignacionService.liberar(1L)
        );

        verify(asignacionRepository, never()).save(any());
    }
}
