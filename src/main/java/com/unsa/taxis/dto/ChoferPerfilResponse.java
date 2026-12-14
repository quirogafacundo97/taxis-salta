package com.unsa.taxis.dto;

public record ChoferPerfilResponse(
        Long id,
        String nombre,
        String apellido,
        String dni,
        String telefonoContacto,
        String estado,
        boolean activo
) {}