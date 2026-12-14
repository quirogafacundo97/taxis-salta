
package com.unsa.taxis.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AsignacionChoferVehiculoDTO {

    private Long id;

    private Long choferId;
    private String choferNombre;
    private String choferApellido;
    private String choferDni;

    private Long vehiculoId;
    private String vehiculoPatente;
    private String vehiculoLicencia;
    private String vehiculoMarca;
    private String vehiculoModelo;

    private OffsetDateTime fechaInicio;
    private OffsetDateTime fechaFin;
}
