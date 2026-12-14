package com.unsa.taxis.controller;

import com.unsa.taxis.dto.CrearTarifasRequest;
import com.unsa.taxis.dto.TarifaDTO;
import com.unsa.taxis.service.TarifaAdministracionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tarifas")
public class TarifaAdministracionController {

    private final TarifaAdministracionService tarifaAdministracionService;

    public TarifaAdministracionController(
            TarifaAdministracionService tarifaAdministracionService) {
        this.tarifaAdministracionService = tarifaAdministracionService;
    }

    @GetMapping
    public ResponseEntity<List<TarifaDTO>> listarTodas() {

        return ResponseEntity.ok(
                tarifaAdministracionService.listarTodas()
        );
    }

    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @PostMapping
    public ResponseEntity<List<TarifaDTO>> crear(
            @Valid @RequestBody CrearTarifasRequest request) {

        List<TarifaDTO> tarifas =
                tarifaAdministracionService.crear(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(tarifas);
    }
}