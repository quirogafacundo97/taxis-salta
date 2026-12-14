package com.unsa.taxis.controller;

import com.unsa.taxis.dto.AsignacionChoferVehiculoDTO;
import com.unsa.taxis.dto.CrearAsignacionRequest;
import com.unsa.taxis.service.AsignacionChoferVehiculoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/asignaciones")
public class AsignacionChoferVehiculoController {

    private final AsignacionChoferVehiculoService asignacionService;

    public AsignacionChoferVehiculoController(
            AsignacionChoferVehiculoService asignacionService) {
        this.asignacionService = asignacionService;
    }

    // Lista las asignaciones vigentes
    @GetMapping
    public ResponseEntity<List<AsignacionChoferVehiculoDTO>> listarVigentes() {
        return ResponseEntity.ok(asignacionService.listarVigentes());
    }

    // Lista el historial completo
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @GetMapping("/historial")
    public ResponseEntity<List<AsignacionChoferVehiculoDTO>> listarHistorial() {
        return ResponseEntity.ok(asignacionService.listarHistorial());
    }

    // Asigna un vehículo o cambia el vehículo actual
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @PostMapping
    public ResponseEntity<AsignacionChoferVehiculoDTO> asignar(
            @Valid @RequestBody CrearAsignacionRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(asignacionService.asignar(request));
    }

    // Libera una asignación vigente
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @PutMapping("/{id}/liberar")
    public ResponseEntity<AsignacionChoferVehiculoDTO> liberar(
            @PathVariable Long id) {

        return ResponseEntity.ok(asignacionService.liberar(id));
    }
}
