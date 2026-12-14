package com.unsa.taxis.service;

import com.unsa.taxis.model.*;
import com.unsa.taxis.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.unsa.taxis.dto.CrearChoferRequest;
import com.unsa.taxis.exception.ConflictoAsignacionException;
import org.mockito.ArgumentCaptor;

import com.unsa.taxis.exception.DniChoferDuplicadoException;
import com.unsa.taxis.exception.TelefonoChoferDuplicadoException;

import com.unsa.taxis.dto.CambiarActivoChoferRequest;

import com.unsa.taxis.exception.ChoferNoEncontradoException;

import java.util.Optional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChoferServiceTest {

    @Mock
    private ChoferRepository choferRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private RolRepository rolRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AsignacionChoferVehiculoRepository asignacionRepository;

    @Mock
    private ViajeRepository viajeRepository;

    private final CalculadorDistanciaService calculadorDistanciaService =
            new CalculadorDistanciaService();

    private ChoferService choferService;

    @BeforeEach
    void setUp() {
        choferService = new ChoferService(
                choferRepository,
                calculadorDistanciaService,
                usuarioRepository,
                rolRepository,
                passwordEncoder,
                asignacionRepository,
                viajeRepository
        );
    }

    @Test
    void debeOrdenarChoferesPorDistanciaAscendente() {

        Chofer juan = Chofer.builder()
                .id(1L)
                .nombre("Juan")
                .apellido("Perez")
                .estado(EstadoChofer.LIBRE)
                .habilitadoAmt(true)
                .latitud(-24.7880)
                .longitud(-65.4120)
                .build();

        Chofer carlos = Chofer.builder()
                .id(2L)
                .nombre("Carlos")
                .apellido("Gomez")
                .estado(EstadoChofer.LIBRE)
                .habilitadoAmt(true)
                .latitud(-24.7850)
                .longitud(-65.4050)
                .build();

        when(choferRepository.findByEstadoAndHabilitadoAmtAndActivo(
                EstadoChofer.LIBRE,
                true,
                true
        )).thenReturn(List.of(carlos, juan));

        var resultado = choferService.buscarChoferesCercanos(
                -24.7885,
                -65.4100,
                5.0
        );

        assertEquals(2, resultado.size());

        assertEquals("Juan", resultado.get(0).getChofer().getNombre());
        assertEquals("Carlos", resultado.get(1).getChofer().getNombre());

        assertTrue(
                resultado.get(0).getDistanciaMetros()
                        < resultado.get(1).getDistanciaMetros()
        );
    }

    @Test
    void noDebeDevolverChoferesFueraDelRadio() {

        Chofer juan = Chofer.builder()
                .id(1L)
                .nombre("Juan")
                .apellido("Perez")
                .estado(EstadoChofer.LIBRE)
                .habilitadoAmt(true)
                .latitud(-24.7880)
                .longitud(-65.4120)
                .build();

        Chofer carlos = Chofer.builder()
                .id(2L)
                .nombre("Carlos")
                .apellido("Gomez")
                .estado(EstadoChofer.LIBRE)
                .habilitadoAmt(true)
                .latitud(-24.7000)
                .longitud(-65.3000)
                .build();

        when(choferRepository.findByEstadoAndHabilitadoAmtAndActivo(
                EstadoChofer.LIBRE,
                true,
                true
        )).thenReturn(List.of(juan, carlos));

        var resultado = choferService.buscarChoferesCercanos(
                -24.7885,
                -65.4100,
                1.0
        );

        assertEquals(1, resultado.size());
        assertEquals("Juan", resultado.get(0).getChofer().getNombre());
    }

    @Test
    void noDebeDevolverChoferesSinUbicacion() {

        Chofer juan = Chofer.builder()
                .id(1L)
                .nombre("Juan")
                .apellido("Perez")
                .estado(EstadoChofer.LIBRE)
                .habilitadoAmt(true)
                .latitud(-24.7880)
                .longitud(-65.4120)
                .build();

        Chofer carlos = Chofer.builder()
                .id(2L)
                .nombre("Carlos")
                .apellido("Gomez")
                .estado(EstadoChofer.LIBRE)
                .habilitadoAmt(true)
                .build();

        when(choferRepository.findByEstadoAndHabilitadoAmtAndActivo(
                EstadoChofer.LIBRE,
                true,
                true
        )).thenReturn(List.of(juan, carlos));

        var resultado = choferService.buscarChoferesCercanos(
                -24.7885,
                -65.4100,
                5.0
        );

        assertEquals(1, resultado.size());
        assertEquals("Juan", resultado.get(0).getChofer().getNombre());
    }

    @Test
    void debeDevolverListaVaciaSiNoHayChoferesEnElRadio() {

        Chofer juan = Chofer.builder()
                .id(1L)
                .nombre("Juan")
                .apellido("Perez")
                .estado(EstadoChofer.LIBRE)
                .habilitadoAmt(true)
                .latitud(-24.7880)
                .longitud(-65.4120)
                .build();

        when(choferRepository.findByEstadoAndHabilitadoAmtAndActivo(
                EstadoChofer.LIBRE,
                true,
                true
        )).thenReturn(List.of(juan));

        var resultado = choferService.buscarChoferesCercanos(
                -24.7885,
                -65.4100,
                0.05
        );

        assertTrue(resultado.isEmpty());
    }

    @Test
    void debeBuscarChoferPorId() {

        Chofer chofer = Chofer.builder()
                .id(1L)
                .nombre("Juan")
                .apellido("Perez")
                .estado(EstadoChofer.LIBRE)
                .habilitadoAmt(true)
                .build();

        when(choferRepository.findById(1L))
                .thenReturn(Optional.of(chofer));

        Chofer resultado = choferService.buscarPorId(1L);

        assertEquals(chofer, resultado);

        verify(choferRepository).findById(1L);
    }

    @Test
    void debeLanzarExcepcionCuandoNoExisteElChofer() {

        when(choferRepository.findById(999L))
                .thenReturn(Optional.empty());

        ChoferNoEncontradoException exception =
                assertThrows(
                        ChoferNoEncontradoException.class,
                        () -> choferService.buscarPorId(999L)
                );

        assertEquals(
                "No se encontró el chofer con id: 999",
                exception.getMessage()
        );

        verify(choferRepository).findById(999L);
    }

    @Test
    void debeActualizarUbicacionDelChofer() {

        Chofer chofer = Chofer.builder()
                .id(1L)
                .nombre("Juan")
                .apellido("Perez")
                .estado(EstadoChofer.LIBRE)
                .habilitadoAmt(true)
                .latitud(-24.7885)
                .longitud(-65.4100)
                .build();

        when(choferRepository.findById(1L))
                .thenReturn(Optional.of(chofer));

        when(choferRepository.save(chofer))
                .thenReturn(chofer);

        Chofer resultado = choferService.actualizarUbicacion(
                1L,
                -24.7000,
                -65.3000
        );

        assertEquals(-24.7000, resultado.getLatitud());
        assertEquals(-65.3000, resultado.getLongitud());

        verify(choferRepository).findById(1L);
        verify(choferRepository).save(chofer);
    }

    @Test
    void debeLanzarExcepcionAlActualizarUbicacionDeChoferInexistente() {

        when(choferRepository.findById(999L))
                .thenReturn(Optional.empty());

        ChoferNoEncontradoException exception =
                assertThrows(
                        ChoferNoEncontradoException.class,
                        () -> choferService.actualizarUbicacion(
                                999L,
                                -24.7000,
                                -65.3000
                        )
                );

        assertEquals(
                "No se encontró el chofer con id: 999",
                exception.getMessage()
        );

        verify(choferRepository).findById(999L);
        verify(choferRepository, never()).save(any());
    }

    @Test
    void noDebePermitirEstablecerEstadoOcupadoManualmente() {

        Chofer chofer = Chofer.builder()
                .id(1L)
                .nombre("Juan")
                .apellido("Perez")
                .estado(EstadoChofer.LIBRE)
                .habilitadoAmt(true)
                .activo(true)
                .build();

        when(choferRepository.findById(1L))
                .thenReturn(Optional.of(chofer));

        assertThrows(
                ConflictoAsignacionException.class,
                () -> choferService.cambiarEstado(
                        1L,
                        EstadoChofer.OCUPADO
                )
        );

        assertEquals(EstadoChofer.LIBRE, chofer.getEstado());

        verify(choferRepository).findById(1L);
        verify(choferRepository, never()).save(any(Chofer.class));
    }

    @Test
    void debePermitirConectarseSiTieneVehiculoAsignado() {

        Chofer chofer = Chofer.builder()
                .id(1L)
                .nombre("Juan")
                .apellido("Perez")
                .estado(EstadoChofer.DESCONECTADO)
                .activo(true)
                .habilitadoAmt(true)
                .build();

        when(choferRepository.findById(1L))
                .thenReturn(Optional.of(chofer));

        when(asignacionRepository.findByChoferAndFechaFinIsNull(chofer))
                .thenReturn(Optional.of(new AsignacionChoferVehiculo()));

        when(choferRepository.save(chofer))
                .thenReturn(chofer);

        Chofer resultado = choferService.cambiarEstado(
                1L,
                EstadoChofer.LIBRE
        );

        assertEquals(EstadoChofer.LIBRE, resultado.getEstado());

        verify(asignacionRepository)
                .findByChoferAndFechaFinIsNull(chofer);

        verify(choferRepository).save(chofer);
    }

    @Test
    void noDebePermitirConectarseSiNoTieneVehiculoAsignado() {

        Chofer chofer = Chofer.builder()
                .id(1L)
                .nombre("Juan")
                .apellido("Perez")
                .estado(EstadoChofer.DESCONECTADO)
                .activo(true)
                .habilitadoAmt(true)
                .build();

        when(choferRepository.findById(1L))
                .thenReturn(Optional.of(chofer));

        when(asignacionRepository.findByChoferAndFechaFinIsNull(chofer))
                .thenReturn(Optional.empty());

        assertThrows(
                ConflictoAsignacionException.class,
                () -> choferService.cambiarEstado(1L, EstadoChofer.LIBRE)
        );

        assertEquals(EstadoChofer.DESCONECTADO, chofer.getEstado());

        verify(choferRepository, never()).save(any(Chofer.class));
    }

    @Test
    void noDebePermitirConectarseSiElChoferEstaInactivo() {

        Chofer chofer = Chofer.builder()
                .id(1L)
                .nombre("Juan")
                .apellido("Perez")
                .estado(EstadoChofer.DESCONECTADO)
                .activo(false)
                .habilitadoAmt(true)
                .build();

        when(choferRepository.findById(1L))
                .thenReturn(Optional.of(chofer));

        assertThrows(
                ConflictoAsignacionException.class,
                () -> choferService.cambiarEstado(1L, EstadoChofer.LIBRE)
        );

        assertEquals(EstadoChofer.DESCONECTADO, chofer.getEstado());

        verify(asignacionRepository, never())
                .findByChoferAndFechaFinIsNull(any(Chofer.class));

        verify(choferRepository, never()).save(any(Chofer.class));
    }

    @Test
    void noDebePermitirConectarseSiNoEstaHabilitadoPorAmt() {

        Chofer chofer = Chofer.builder()
                .id(1L)
                .nombre("Juan")
                .apellido("Perez")
                .estado(EstadoChofer.DESCONECTADO)
                .activo(true)
                .habilitadoAmt(false)
                .build();

        when(choferRepository.findById(1L))
                .thenReturn(Optional.of(chofer));

        assertThrows(
                ConflictoAsignacionException.class,
                () -> choferService.cambiarEstado(1L, EstadoChofer.LIBRE)
        );

        assertEquals(EstadoChofer.DESCONECTADO, chofer.getEstado());

        verify(asignacionRepository, never())
                .findByChoferAndFechaFinIsNull(any(Chofer.class));

        verify(choferRepository, never()).save(any(Chofer.class));
    }

    @Test
    void debePermitirDesconectarseSiNoTieneViajeEnCurso() {

        Chofer chofer = Chofer.builder()
                .id(1L)
                .nombre("Juan")
                .apellido("Perez")
                .estado(EstadoChofer.LIBRE)
                .activo(true)
                .habilitadoAmt(true)
                .build();

        when(choferRepository.findById(1L))
                .thenReturn(Optional.of(chofer));

        when(viajeRepository.existsByChofer_IdAndEstado(
                1L,
                EstadoViaje.EN_CURSO
        )).thenReturn(false);

        when(choferRepository.save(chofer))
                .thenReturn(chofer);

        Chofer resultado = choferService.cambiarEstado(
                1L,
                EstadoChofer.DESCONECTADO
        );

        assertEquals(EstadoChofer.DESCONECTADO, resultado.getEstado());

        verify(viajeRepository).existsByChofer_IdAndEstado(
                1L,
                EstadoViaje.EN_CURSO
        );

        verify(choferRepository).save(chofer);
    }

    @Test
    void noDebePermitirDesconectarseSiTieneViajeEnCurso() {

        Chofer chofer = Chofer.builder()
                .id(1L)
                .nombre("Juan")
                .apellido("Perez")
                .estado(EstadoChofer.LIBRE)
                .activo(true)
                .habilitadoAmt(true)
                .build();

        when(choferRepository.findById(1L))
                .thenReturn(Optional.of(chofer));

        when(viajeRepository.existsByChofer_IdAndEstado(
                1L,
                EstadoViaje.EN_CURSO
        )).thenReturn(true);

        assertThrows(
                ConflictoAsignacionException.class,
                () -> choferService.cambiarEstado(
                        1L,
                        EstadoChofer.DESCONECTADO
                )
        );

        assertEquals(EstadoChofer.LIBRE, chofer.getEstado());

        verify(viajeRepository).existsByChofer_IdAndEstado(
                1L,
                EstadoViaje.EN_CURSO
        );

        verify(choferRepository, never()).save(any(Chofer.class));
    }

    @Test
    void noDebeGuardarCambiosSiElEstadoSolicitadoEsElActual() {

        Chofer chofer = Chofer.builder()
                .id(1L)
                .nombre("Juan")
                .apellido("Perez")
                .estado(EstadoChofer.LIBRE)
                .activo(true)
                .habilitadoAmt(true)
                .build();

        when(choferRepository.findById(1L))
                .thenReturn(Optional.of(chofer));

        Chofer resultado = choferService.cambiarEstado(
                1L,
                EstadoChofer.LIBRE
        );

        assertEquals(EstadoChofer.LIBRE, resultado.getEstado());
        assertSame(chofer, resultado);

        verify(choferRepository).findById(1L);
        verify(choferRepository, never()).save(any(Chofer.class));

        verifyNoInteractions(asignacionRepository, viajeRepository);
    }

    @Test
    void debeLanzarExcepcionAlCambiarEstadoDeChoferInexistente() {

        when(choferRepository.findById(999L))
                .thenReturn(Optional.empty());

        ChoferNoEncontradoException exception =
                assertThrows(
                        ChoferNoEncontradoException.class,
                        () -> choferService.cambiarEstado(
                                999L,
                                EstadoChofer.OCUPADO
                        )
                );

        assertEquals(
                "No se encontró el chofer con id: 999",
                exception.getMessage()
        );

        verify(choferRepository).findById(999L);
        verify(choferRepository, never()).save(any());
    }

    @Test
    void debeListarSoloChoferesDisponibles() {

        Chofer juan = Chofer.builder()
                .id(1L)
                .nombre("Juan")
                .estado(EstadoChofer.LIBRE)
                .habilitadoAmt(true)
                .activo(true)
                .latitud(-24.7880)
                .longitud(-65.4120)
                .build();

        Chofer carlos = Chofer.builder()
                .id(2L)
                .nombre("Carlos")
                .estado(EstadoChofer.OCUPADO)
                .habilitadoAmt(true)
                .activo(true)
                .latitud(-24.7850)
                .longitud(-65.4050)
                .build();

        Chofer pedro = Chofer.builder()
                .id(3L)
                .nombre("Pedro")
                .estado(EstadoChofer.LIBRE)
                .habilitadoAmt(false)
                .activo(true)
                .latitud(-24.7860)
                .longitud(-65.4070)
                .build();

        Chofer miguel = Chofer.builder()
                .id(4L)
                .nombre("Miguel")
                .estado(EstadoChofer.LIBRE)
                .habilitadoAmt(true)
                .activo(true)
                .build();

        Chofer roberto = Chofer.builder()
                .id(5L)
                .nombre("Roberto")
                .estado(EstadoChofer.LIBRE)
                .habilitadoAmt(true)
                .activo(false)
                .latitud(-24.7870)
                .longitud(-65.4110)
                .build();

        when(choferRepository.findByEstadoAndHabilitadoAmtAndActivo(
                EstadoChofer.LIBRE,
                true,
                true
        )).thenReturn(List.of(juan));

        List<Chofer> resultado = choferService.listarDisponibles();

        assertEquals(1, resultado.size());
        assertEquals("Juan", resultado.get(0).getNombre());

        assertFalse(resultado.contains(carlos));
        assertFalse(resultado.contains(pedro));
        assertFalse(resultado.contains(miguel));
        assertFalse(resultado.contains(roberto));

        verify(choferRepository)
                .findByEstadoAndHabilitadoAmtAndActivo(
                        EstadoChofer.LIBRE,
                        true,
                        true
                );
    }

    @Test
    void debeDevolverListaVaciaSiNoHayChoferesDisponibles() {

        when(choferRepository.findByEstadoAndHabilitadoAmtAndActivo(
                EstadoChofer.LIBRE,
                true,
                true
        )).thenReturn(List.of());

        List<Chofer> resultado = choferService.listarDisponibles();

        assertTrue(resultado.isEmpty());

        verify(choferRepository)
                .findByEstadoAndHabilitadoAmtAndActivo(
                        EstadoChofer.LIBRE,
                        true,
                        true
                );
    }

    @Test
    void debeCrearChoferYUsuarioAsociado() {

        CrearChoferRequest request = new CrearChoferRequest(
                "Juan",
                "Perez",
                "30111222",
                "3875551234",
                true,
                "ClaveInicial123"
        );

        Rol rolChofer = Rol.builder()
                .id(3L)
                .nombre("ROLE_CHOFER")
                .build();

        when(choferRepository.findByDni("30111222"))
                .thenReturn(Optional.empty());

        when(usuarioRepository.existsByUsername("30111222"))
                .thenReturn(false);

        when(choferRepository.findByTelefonoContacto("3875551234"))
                .thenReturn(Optional.empty());

        when(rolRepository.findByNombre("ROLE_CHOFER"))
                .thenReturn(Optional.of(rolChofer));

        when(passwordEncoder.encode("ClaveInicial123"))
                .thenReturn("password-encriptada");

        when(choferRepository.save(any(Chofer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Chofer resultado = choferService.crear(request);

        assertEquals("Juan", resultado.getNombre());
        assertEquals("Perez", resultado.getApellido());
        assertEquals("30111222", resultado.getDni());
        assertEquals("3875551234", resultado.getTelefonoContacto());
        assertTrue(resultado.getActivo());
        assertTrue(resultado.getHabilitadoAmt());
        assertEquals(EstadoChofer.DESCONECTADO, resultado.getEstado());

        verify(choferRepository).save(any(Chofer.class));

        ArgumentCaptor<Usuario> usuarioCaptor =
                ArgumentCaptor.forClass(Usuario.class);

        verify(usuarioRepository).save(usuarioCaptor.capture());

        Usuario usuarioCreado = usuarioCaptor.getValue();

        assertEquals("30111222", usuarioCreado.getUsername());
        assertEquals("password-encriptada", usuarioCreado.getPassword());
        assertEquals("Juan Perez", usuarioCreado.getNombreCompleto());
        assertTrue(usuarioCreado.getActivo());
        assertTrue(usuarioCreado.getDebeCambiarPassword());
        assertEquals(resultado, usuarioCreado.getChofer());
        assertTrue(usuarioCreado.getRoles().contains(rolChofer));

        verify(passwordEncoder).encode("ClaveInicial123");
    }

    @Test
    void noDebeCrearChoferSiElDniYaExiste() {

        CrearChoferRequest request = new CrearChoferRequest(
                "Juan",
                "Perez",
                "30111222",
                "3875551234",
                true,
                "ClaveInicial123"
        );

        when(choferRepository.findByDni("30111222"))
                .thenReturn(Optional.of(new Chofer()));

        assertThrows(
                DniChoferDuplicadoException.class,
                () -> choferService.crear(request)
        );

        verify(choferRepository, never()).save(any(Chofer.class));
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void noDebeCrearChoferSiElTelefonoYaExiste() {

        CrearChoferRequest request = new CrearChoferRequest(
                "Juan",
                "Perez",
                "30111222",
                "3875551234",
                true,
                "ClaveInicial123"
        );

        when(choferRepository.findByDni("30111222"))
                .thenReturn(Optional.empty());

        when(usuarioRepository.existsByUsername("30111222"))
                .thenReturn(false);

        when(choferRepository.findByTelefonoContacto("3875551234"))
                .thenReturn(Optional.of(new Chofer()));

        assertThrows(
                TelefonoChoferDuplicadoException.class,
                () -> choferService.crear(request)
        );

        verify(choferRepository, never()).save(any(Chofer.class));
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void debeDesactivarChoferYUsuarioAsociado() {

        Chofer chofer = Chofer.builder()
                .id(10L)
                .nombre("Juan")
                .apellido("Perez")
                .dni("30111222")
                .telefonoContacto("3875551234")
                .habilitadoAmt(true)
                .activo(true)
                .estado(EstadoChofer.DESCONECTADO)
                .build();

        Usuario usuario = Usuario.builder()
                .id(20L)
                .username("30111222")
                .activo(true)
                .chofer(chofer)
                .build();

        when(choferRepository.findById(10L))
                .thenReturn(Optional.of(chofer));

        when(usuarioRepository.findByChoferId(10L))
                .thenReturn(Optional.of(usuario));

        when(choferRepository.save(any(Chofer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Chofer resultado = choferService.cambiarActivo(
                10L,
                new CambiarActivoChoferRequest(false)
        );

        assertFalse(resultado.getActivo());
        assertFalse(usuario.getActivo());

        verify(choferRepository).save(chofer);
        verify(usuarioRepository).save(usuario);
    }

    @Test
    void noDebeCambiarActivoSiElChoferNoExiste() {

        when(choferRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                ChoferNoEncontradoException.class,
                () -> choferService.cambiarActivo(
                        999L,
                        new CambiarActivoChoferRequest(false)
                )
        );

        verify(choferRepository, never()).save(any(Chofer.class));
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void debeActualizarTelefonoDelChofer() {

        Chofer chofer = Chofer.builder()
                .id(10L)
                .nombre("Juan")
                .apellido("Perez")
                .dni("30111222")
                .telefonoContacto("3875551234")
                .build();

        when(choferRepository.findById(10L))
                .thenReturn(Optional.of(chofer));

        when(choferRepository.findByTelefonoContacto("3875559999"))
                .thenReturn(Optional.empty());

        when(choferRepository.save(chofer))
                .thenReturn(chofer);

        Chofer resultado = choferService.actualizarTelefono(
                10L,
                "3875559999"
        );

        assertEquals("3875559999", resultado.getTelefonoContacto());

        verify(choferRepository).findById(10L);
        verify(choferRepository).findByTelefonoContacto("3875559999");
        verify(choferRepository).save(chofer);
    }

    @Test
    void noDebeActualizarTelefonoSiYaPerteneceAOtroChofer() {

        Chofer chofer = Chofer.builder()
                .id(10L)
                .telefonoContacto("3875551234")
                .build();

        Chofer otroChofer = Chofer.builder()
                .id(20L)
                .telefonoContacto("3875559999")
                .build();

        when(choferRepository.findById(10L))
                .thenReturn(Optional.of(chofer));

        when(choferRepository.findByTelefonoContacto("3875559999"))
                .thenReturn(Optional.of(otroChofer));

        assertThrows(
                TelefonoChoferDuplicadoException.class,
                () -> choferService.actualizarTelefono(
                        10L,
                        "3875559999"
                )
        );

        assertEquals("3875551234", chofer.getTelefonoContacto());

        verify(choferRepository, never()).save(any(Chofer.class));
    }

    @Test
    void debePermitirConservarElTelefonoActualDelChofer() {

        Chofer chofer = Chofer.builder()
                .id(10L)
                .telefonoContacto("3875551234")
                .build();

        when(choferRepository.findById(10L))
                .thenReturn(Optional.of(chofer));

        when(choferRepository.findByTelefonoContacto("3875551234"))
                .thenReturn(Optional.of(chofer));

        when(choferRepository.save(chofer))
                .thenReturn(chofer);

        Chofer resultado = choferService.actualizarTelefono(
                10L,
                "3875551234"
        );

        assertEquals("3875551234", resultado.getTelefonoContacto());

        verify(choferRepository).save(chofer);
    }
}