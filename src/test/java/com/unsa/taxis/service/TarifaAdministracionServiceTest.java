package com.unsa.taxis.service;

import com.unsa.taxis.dto.CrearTarifasRequest;
import com.unsa.taxis.dto.TarifaDTO;
import com.unsa.taxis.exception.ConflictoTarifaException;
import com.unsa.taxis.model.Tarifa;
import com.unsa.taxis.model.TipoTarifa;
import com.unsa.taxis.repository.TarifaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TarifaAdministracionServiceTest {

    private static final ZoneId ZONA_HORARIA =
            ZoneId.of("America/Argentina/Salta");

    @Mock
    private TarifaRepository tarifaRepository;

    private TarifaAdministracionService tarifaAdministracionService;

    @BeforeEach
    void setUp() {
        tarifaAdministracionService =
                new TarifaAdministracionService(tarifaRepository);
    }

    private Tarifa crearTarifa(
            Long id,
            TipoTarifa tipo,
            LocalDate fechaDesde,
            LocalDate fechaHasta,
            int bajadaBandera,
            int valorFicha
    ) {
        return Tarifa.builder()
                .id(id)
                .tipo(tipo)
                .bajadaBandera(
                        java.math.BigDecimal.valueOf(bajadaBandera)
                )
                .valorFicha(
                        java.math.BigDecimal.valueOf(valorFicha)
                )
                .fechaDesde(fechaDesde)
                .fechaHasta(fechaHasta)
                .build();
    }

    private CrearTarifasRequest crearRequest(LocalDate fechaDesde) {

        return new CrearTarifasRequest(
                fechaDesde,
                new CrearTarifasRequest.TarifaValoresRequest(
                        1500,
                        150
                ),
                new CrearTarifasRequest.TarifaValoresRequest(
                        1800,
                        180
                )
        );
    }

    private List<Tarifa> crearHistorialActual() {

        return List.of(
                crearTarifa(
                        1L,
                        TipoTarifa.DIURNA,
                        LocalDate.of(2025, 12, 22),
                        LocalDate.of(2026, 9, 30),
                        980,
                        98
                ),
                crearTarifa(
                        2L,
                        TipoTarifa.NOCTURNA,
                        LocalDate.of(2025, 12, 22),
                        LocalDate.of(2026, 9, 30),
                        1176,
                        118
                ),
                crearTarifa(
                        3L,
                        TipoTarifa.DIURNA,
                        LocalDate.of(2026, 10, 1),
                        null,
                        1176,
                        118
                ),
                crearTarifa(
                        4L,
                        TipoTarifa.NOCTURNA,
                        LocalDate.of(2026, 10, 1),
                        null,
                        1411,
                        142
                )
        );
    }

    @Test
    void debeListarTodasLasTarifasOrdenadasPorFecha() {

        Tarifa diurnaAnterior = crearTarifa(
                1L,
                TipoTarifa.DIURNA,
                LocalDate.of(2025, 12, 22),
                LocalDate.of(2026, 9, 30),
                980,
                98
        );

        Tarifa diurnaActual = crearTarifa(
                2L,
                TipoTarifa.DIURNA,
                LocalDate.of(2026, 10, 1),
                null,
                1176,
                118
        );

        Tarifa nocturnaActual = crearTarifa(
                3L,
                TipoTarifa.NOCTURNA,
                LocalDate.of(2026, 10, 1),
                null,
                1411,
                142
        );

        when(tarifaRepository.findAll())
                .thenReturn(List.of(
                        diurnaAnterior,
                        nocturnaActual,
                        diurnaActual
                ));

        List<TarifaDTO> resultado =
                tarifaAdministracionService.listarTodas();

        assertEquals(3, resultado.size());

        assertEquals(2L, resultado.get(0).id());
        assertEquals(TipoTarifa.DIURNA, resultado.get(0).tipo());

        assertEquals(3L, resultado.get(1).id());
        assertEquals(TipoTarifa.NOCTURNA, resultado.get(1).tipo());

        assertEquals(1L, resultado.get(2).id());

        verify(tarifaRepository).findAll();
    }

    @Test
    void debeDevolverListaVaciaSiNoHayTarifas() {

        when(tarifaRepository.findAll())
                .thenReturn(List.of());

        List<TarifaDTO> resultado =
                tarifaAdministracionService.listarTodas();

        assertTrue(resultado.isEmpty());

        verify(tarifaRepository).findAll();
    }

    @Test
    void debeCrearTarifasDiurnaYNocturnaCorrectamente() {

        LocalDate nuevaFecha =
                LocalDate.now(ZONA_HORARIA).plusDays(30);

        List<Tarifa> historial = crearHistorialActual();

        when(tarifaRepository.buscarTodasParaActualizar())
                .thenReturn(historial);

        when(tarifaRepository.saveAll(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<TarifaDTO> resultado =
                tarifaAdministracionService.crear(
                        crearRequest(nuevaFecha)
                );

        assertEquals(2, resultado.size());

        TarifaDTO diurna = resultado.get(0);
        TarifaDTO nocturna = resultado.get(1);

        assertEquals(TipoTarifa.DIURNA, diurna.tipo());
        assertEquals(TipoTarifa.NOCTURNA, nocturna.tipo());

        assertEquals(
                java.math.BigDecimal.valueOf(1500),
                diurna.bajadaBandera()
        );

        assertEquals(
                java.math.BigDecimal.valueOf(150),
                diurna.valorFicha()
        );

        assertEquals(
                java.math.BigDecimal.valueOf(1800),
                nocturna.bajadaBandera()
        );

        assertEquals(
                java.math.BigDecimal.valueOf(180),
                nocturna.valorFicha()
        );

        assertEquals(nuevaFecha, diurna.fechaDesde());
        assertEquals(nuevaFecha, nocturna.fechaDesde());

        assertNull(diurna.fechaHasta());
        assertNull(nocturna.fechaHasta());

        verify(tarifaRepository).buscarTodasParaActualizar();
        verify(tarifaRepository).saveAll(anyList());
    }

    @Test
    void debeCerrarTarifasAnterioresElDiaPrevioANuevaVigencia() {

        LocalDate nuevaFecha =
                LocalDate.now(ZONA_HORARIA).plusDays(30);

        LocalDate diaAnterior = nuevaFecha.minusDays(1);

        List<Tarifa> historial = crearHistorialActual();

        Tarifa diurnaActual = historial.get(2);
        Tarifa nocturnaActual = historial.get(3);

        when(tarifaRepository.buscarTodasParaActualizar())
                .thenReturn(historial);

        when(tarifaRepository.saveAll(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        tarifaAdministracionService.crear(
                crearRequest(nuevaFecha)
        );

        assertEquals(diaAnterior, diurnaActual.getFechaHasta());
        assertEquals(diaAnterior, nocturnaActual.getFechaHasta());

        // Los períodos históricos anteriores no deben modificarse.
        assertEquals(
                LocalDate.of(2026, 9, 30),
                historial.get(0).getFechaHasta()
        );

        assertEquals(
                LocalDate.of(2026, 9, 30),
                historial.get(1).getFechaHasta()
        );

        verify(tarifaRepository).saveAll(anyList());
    }

    @Test
    void noDebeCrearTarifasConFechaDeHoy() {

        LocalDate hoy = LocalDate.now(ZONA_HORARIA);

        assertThrows(
                ConflictoTarifaException.class,
                () -> tarifaAdministracionService.crear(
                        crearRequest(hoy)
                )
        );

        verifyNoInteractions(tarifaRepository);
    }

    @Test
    void noDebeCrearTarifasConFechaPasada() {

        LocalDate ayer =
                LocalDate.now(ZONA_HORARIA).minusDays(1);

        assertThrows(
                ConflictoTarifaException.class,
                () -> tarifaAdministracionService.crear(
                        crearRequest(ayer)
                )
        );

        verifyNoInteractions(tarifaRepository);
    }

    @Test
    void noDebeCrearTarifasConFechaAnteriorALaUltimaRegistrada() {

        LocalDate hoy = LocalDate.now(ZONA_HORARIA);

        LocalDate fechaRegistrada = hoy.plusDays(60);
        LocalDate nuevaFecha = hoy.plusDays(30);

        List<Tarifa> historial = List.of(
                crearTarifa(
                        1L,
                        TipoTarifa.DIURNA,
                        fechaRegistrada,
                        null,
                        1500,
                        150
                ),
                crearTarifa(
                        2L,
                        TipoTarifa.NOCTURNA,
                        fechaRegistrada,
                        null,
                        1800,
                        180
                )
        );

        when(tarifaRepository.buscarTodasParaActualizar())
                .thenReturn(historial);

        assertThrows(
                ConflictoTarifaException.class,
                () -> tarifaAdministracionService.crear(
                        crearRequest(nuevaFecha)
                )
        );

        assertNull(historial.get(0).getFechaHasta());
        assertNull(historial.get(1).getFechaHasta());

        verify(tarifaRepository, never()).saveAll(anyList());
    }

    @Test
    void noDebeCrearTarifasSiElHistorialEstaVacio() {

        LocalDate nuevaFecha =
                LocalDate.now(ZONA_HORARIA).plusDays(30);

        when(tarifaRepository.buscarTodasParaActualizar())
                .thenReturn(List.of());

        assertThrows(
                ConflictoTarifaException.class,
                () -> tarifaAdministracionService.crear(
                        crearRequest(nuevaFecha)
                )
        );

        verify(tarifaRepository, never()).saveAll(anyList());
    }

    @Test
    void noDebeModificarTarifaDiurnaSiFaltaLaNocturnaAnterior() {

        LocalDate nuevaFecha =
                LocalDate.now(ZONA_HORARIA).plusDays(30);

        Tarifa diurna = crearTarifa(
                1L,
                TipoTarifa.DIURNA,
                LocalDate.now(ZONA_HORARIA).minusDays(10),
                null,
                1176,
                118
        );

        when(tarifaRepository.buscarTodasParaActualizar())
                .thenReturn(List.of(diurna));

        assertThrows(
                ConflictoTarifaException.class,
                () -> tarifaAdministracionService.crear(
                        crearRequest(nuevaFecha)
                )
        );

        assertNull(diurna.getFechaHasta());

        verify(tarifaRepository, never()).saveAll(anyList());
    }

    @Test
    void noDebeModificarHistorialSiHayTarifasDiurnasDuplicadas() {

        LocalDate nuevaFecha =
                LocalDate.now(ZONA_HORARIA).plusDays(30);

        LocalDate fechaInicio =
                LocalDate.now(ZONA_HORARIA).minusDays(10);

        Tarifa diurnaUno = crearTarifa(
                1L,
                TipoTarifa.DIURNA,
                fechaInicio,
                null,
                1176,
                118
        );

        Tarifa diurnaDos = crearTarifa(
                2L,
                TipoTarifa.DIURNA,
                fechaInicio,
                null,
                1200,
                120
        );

        Tarifa nocturna = crearTarifa(
                3L,
                TipoTarifa.NOCTURNA,
                fechaInicio,
                null,
                1411,
                142
        );

        when(tarifaRepository.buscarTodasParaActualizar())
                .thenReturn(List.of(
                        diurnaUno,
                        diurnaDos,
                        nocturna
                ));

        assertThrows(
                ConflictoTarifaException.class,
                () -> tarifaAdministracionService.crear(
                        crearRequest(nuevaFecha)
                )
        );

        assertNull(diurnaUno.getFechaHasta());
        assertNull(diurnaDos.getFechaHasta());
        assertNull(nocturna.getFechaHasta());

        verify(tarifaRepository, never()).saveAll(anyList());
    }
}
