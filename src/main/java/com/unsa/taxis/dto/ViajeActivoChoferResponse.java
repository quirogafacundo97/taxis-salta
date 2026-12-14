package com.unsa.taxis.dto;

import java.math.BigDecimal;

public record ViajeActivoChoferResponse(
        Long viajeId,
        String estado,
        String direccionOrigen,
        Double latitudOrigen,
        Double longitudOrigen,
        String direccionDestino,
        Double latitudDestino,
        Double longitudDestino,
        String tipoTarifa,
        BigDecimal costoEstimado,
        String rutaGeometria,
        Integer distanciaMetros,
        Integer duracionSegundos
) {}