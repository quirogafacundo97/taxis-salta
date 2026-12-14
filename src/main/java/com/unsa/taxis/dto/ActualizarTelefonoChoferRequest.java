package com.unsa.taxis.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ActualizarTelefonoChoferRequest(

        @NotBlank
        @Size(max = 20)
        String telefonoContacto

) {}