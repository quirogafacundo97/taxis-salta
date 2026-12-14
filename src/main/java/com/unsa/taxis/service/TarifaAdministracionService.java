
package com.unsa.taxis.service;

import com.unsa.taxis.dto.CrearTarifasRequest;
import com.unsa.taxis.dto.TarifaDTO;
import com.unsa.taxis.exception.ConflictoTarifaException;
import com.unsa.taxis.model.Tarifa;
import com.unsa.taxis.model.TipoTarifa;
import com.unsa.taxis.repository.TarifaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
public class TarifaAdministracionService {

    private static final ZoneId ZONA_HORARIA =
            ZoneId.of("America/Argentina/Salta");

    private final TarifaRepository tarifaRepository;

    public TarifaAdministracionService(TarifaRepository tarifaRepository) {
        this.tarifaRepository = tarifaRepository;
    }

    @Transactional(readOnly = true)
    public List<TarifaDTO> listarTodas() {

        return tarifaRepository.findAll()
                .stream()
                .sorted((a, b) -> {
                    int comparacionFecha =
                            b.getFechaDesde().compareTo(a.getFechaDesde());

                    if (comparacionFecha != 0) {
                        return comparacionFecha;
                    }

                    return a.getTipo().compareTo(b.getTipo());
                })
                .map(this::convertirADTO)
                .toList();
    }

    @Transactional
    public List<TarifaDTO> crear(CrearTarifasRequest request) {

        LocalDate hoy = LocalDate.now(ZONA_HORARIA);
        LocalDate nuevaFecha = request.fechaDesde();

        if (!nuevaFecha.isAfter(hoy)) {
            throw new ConflictoTarifaException(
                    "La fecha de vigencia debe ser posterior al día de hoy."
            );
        }

        // Bloquea los registros existentes durante la operación.
        List<Tarifa> historial =
                tarifaRepository.buscarTodasParaActualizar();

        if (historial.isEmpty()) {
            throw new ConflictoTarifaException(
                    "No existen tarifas anteriores para establecer una nueva vigencia."
            );
        }

        LocalDate ultimaFechaRegistrada = historial.stream()
                .map(Tarifa::getFechaDesde)
                .max(LocalDate::compareTo)
                .orElseThrow();

        if (!nuevaFecha.isAfter(ultimaFechaRegistrada)) {
            throw new ConflictoTarifaException(
                    "La nueva fecha debe ser posterior a la última vigencia registrada: "
                            + ultimaFechaRegistrada
            );
        }

        LocalDate diaAnterior = nuevaFecha.minusDays(1);

        Tarifa diurnaAnterior = buscarTarifaAnterior(
                historial,
                TipoTarifa.DIURNA,
                diaAnterior
        );

        Tarifa nocturnaAnterior = buscarTarifaAnterior(
                historial,
                TipoTarifa.NOCTURNA,
                diaAnterior
        );

        // Cierra las vigencias anteriores el día previo al nuevo período.
        diurnaAnterior.setFechaHasta(diaAnterior);
        nocturnaAnterior.setFechaHasta(diaAnterior);

        Tarifa nuevaDiurna = crearTarifa(
                TipoTarifa.DIURNA,
                request.diurna(),
                nuevaFecha
        );

        Tarifa nuevaNocturna = crearTarifa(
                TipoTarifa.NOCTURNA,
                request.nocturna(),
                nuevaFecha
        );

        List<Tarifa> guardadas = tarifaRepository.saveAll(
                List.of(nuevaDiurna, nuevaNocturna)
        );

        return guardadas.stream()
                .map(this::convertirADTO)
                .toList();
    }

    private Tarifa buscarTarifaAnterior(
            List<Tarifa> historial,
            TipoTarifa tipo,
            LocalDate fecha
    ) {

        List<Tarifa> encontradas = historial.stream()
                .filter(tarifa -> tarifa.getTipo() == tipo)
                .filter(tarifa ->
                        !tarifa.getFechaDesde().isAfter(fecha)
                )
                .filter(tarifa ->
                        tarifa.getFechaHasta() == null
                                || !tarifa.getFechaHasta().isBefore(fecha)
                )
                .toList();

        if (encontradas.size() != 1) {
            throw new ConflictoTarifaException(
                    "El historial debe contener exactamente una tarifa "
                            + tipo + " vigente el día " + fecha
                            + ". Se encontraron " + encontradas.size() + "."
            );
        }

        return encontradas.get(0);
    }

    private Tarifa crearTarifa(
            TipoTarifa tipo,
            CrearTarifasRequest.TarifaValoresRequest valores,
            LocalDate fechaDesde
    ) {

        return Tarifa.builder()
                .tipo(tipo)
                .bajadaBandera(BigDecimal.valueOf(valores.bajadaBandera()))
                .valorFicha(BigDecimal.valueOf(valores.valorFicha()))
                .fechaDesde(fechaDesde)
                .fechaHasta(null)
                .build();
    }

    private TarifaDTO convertirADTO(Tarifa tarifa) {

        return new TarifaDTO(
                tarifa.getId(),
                tarifa.getTipo(),
                tarifa.getBajadaBandera(),
                tarifa.getValorFicha(),
                tarifa.getFechaDesde(),
                tarifa.getFechaHasta()
        );
    }
}
