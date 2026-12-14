package com.unsa.taxis.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CrearAsignacionRequest {

    @NotNull(message = "El chofer es obligatorio")
    private Long choferId;

    @NotNull(message = "El vehículo es obligatorio")
    private Long vehiculoId;
}
