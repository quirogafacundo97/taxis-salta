package com.unsa.taxis.dto;

import jakarta.validation.constraints.NotNull;

public record CambiarActivoChoferRequest(

        @NotNull(message = "Debe indicar si el chofer está activo")
        Boolean activo

) {
}