package com.unsa.taxis.dto;

import com.unsa.taxis.model.TipoTarifa;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TarifaDTO(

        Long id,
        TipoTarifa tipo,
        BigDecimal bajadaBandera,
        BigDecimal valorFicha,
        LocalDate fechaDesde,
        LocalDate fechaHasta

) {
}
