package com.unsa.taxis.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public record CrearTarifasRequest(

        @NotNull(message = "La fecha de vigencia es obligatoria")
        LocalDate fechaDesde,

        @NotNull(message = "La tarifa diurna es obligatoria")
        @Valid
        TarifaValoresRequest diurna,

        @NotNull(message = "La tarifa nocturna es obligatoria")
        @Valid
        TarifaValoresRequest nocturna

) {

    public record TarifaValoresRequest(

            @NotNull(message = "La bajada de bandera es obligatoria")
            @Positive(message = "La bajada de bandera debe ser mayor que cero")
            @Max(value = 99999999, message = "La bajada de bandera supera el máximo permitido")
            Integer bajadaBandera,

            @NotNull(message = "El valor de ficha es obligatorio")
            @Positive(message = "El valor de ficha debe ser mayor que cero")
            @Max(value = 99999999, message = "El valor de ficha supera el máximo permitido")
            Integer valorFicha

    ) {
    }
}
