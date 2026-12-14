package com.unsa.taxis.controller;

import com.unsa.taxis.dto.*;
import com.unsa.taxis.model.Chofer;
import com.unsa.taxis.service.ChoferService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.RequestParam;
import com.unsa.taxis.service.OfertaViajeService;

import java.util.List;

import com.unsa.taxis.service.UsuarioAutenticadoService;

import org.springframework.security.core.Authentication;
import com.unsa.taxis.exception.AccesoNoAutorizadoException;

import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/choferes")
public class ChoferController {

    private final ChoferService choferService;
    private final OfertaViajeService ofertaViajeService;
    private final UsuarioAutenticadoService usuarioAutenticadoService;

    public ChoferController(
            ChoferService choferService,
            OfertaViajeService ofertaViajeService,
            UsuarioAutenticadoService usuarioAutenticadoService) {

        this.choferService = choferService;
        this.ofertaViajeService = ofertaViajeService;
        this.usuarioAutenticadoService = usuarioAutenticadoService;
    }

    @PostMapping
    public ResponseEntity<Chofer> crear(
            @Valid @RequestBody CrearChoferRequest request) {

        Chofer chofer = choferService.crear(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(chofer);
    }

    @GetMapping
    public ResponseEntity<List<Chofer>> obtenerTodos() {
        List<Chofer> choferes = choferService.listarTodos();
        return ResponseEntity.ok(choferes);
    }

    @PutMapping("/{id}/activo")
    public ResponseEntity<Chofer> cambiarActivo(
            @PathVariable Long id,
            @Valid @RequestBody CambiarActivoChoferRequest request) {

        return ResponseEntity.ok(
                choferService.cambiarActivo(id, request)
        );
    }

    @PutMapping("/{id}/telefono")
    public ResponseEntity<Chofer> actualizarTelefono(
            @PathVariable Long id,
            @Valid @RequestBody ActualizarTelefonoChoferRequest request) {

        return ResponseEntity.ok(
                choferService.actualizarTelefono(
                        id,
                        request.telefonoContacto()
                )
        );
    }

    @GetMapping("/disponibles")
    public ResponseEntity<List<Chofer>> obtenerDisponibles() {

        return ResponseEntity.ok(
                choferService.listarDisponibles()
        );
    }

    @GetMapping("/cercanos")
    public ResponseEntity<List<ChoferCercanoResponse>> buscarChoferesCercanos(
            @RequestParam Double latitud,
            @RequestParam Double longitud,
            @RequestParam(defaultValue = "5") Double radioKm) {

        return ResponseEntity.ok(
                choferService.buscarChoferesCercanos(
                        latitud,
                        longitud,
                        radioKm
                )
        );
    }


    @GetMapping("/{id}")
    public ResponseEntity<Chofer> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(
                choferService.buscarPorId(id)
        );
    }

    @GetMapping("/me")
    public ResponseEntity<ChoferPerfilResponse> obtenerMiPerfil(
            Authentication authentication) {

        Chofer chofer = usuarioAutenticadoService.obtenerChofer(authentication);

        ChoferPerfilResponse response = new ChoferPerfilResponse(
                chofer.getId(),
                chofer.getNombre(),
                chofer.getApellido(),
                chofer.getDni(),
                chofer.getTelefonoContacto(),
                chofer.getEstado().name(),
                Boolean.TRUE.equals(chofer.getActivo())
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/me/viaje-activo")
    public ResponseEntity<ViajeActivoChoferResponse> obtenerMiViajeActivo(
            Authentication authentication) {

        Chofer chofer = usuarioAutenticadoService.obtenerChofer(authentication);

        return choferService.obtenerViajeActivo(chofer.getId())
                .map(viaje -> ResponseEntity.ok(
                        new ViajeActivoChoferResponse(
                                viaje.getId(),
                                viaje.getEstado().name(),
                                viaje.getDireccionOrigen(),
                                viaje.getLatitudOrigen(),
                                viaje.getLongitudOrigen(),
                                viaje.getDireccionDestino(),
                                viaje.getLatitudDestino(),
                                viaje.getLongitudDestino(),
                                viaje.getTipoTarifa().name(),
                                viaje.getCostoEstimado(),
                                viaje.getRutaGeometria(),
                                viaje.getDistanciaMetros(),
                                viaje.getDuracionSegundos()
                        )
                ))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping("/{id}/ubicacion")
    public ResponseEntity<Chofer> actualizarUbicacion(
            @PathVariable Long id,
            @Valid @RequestBody ActualizarUbicacionRequest request,
            Authentication authentication) {

        Chofer choferAutenticado = usuarioAutenticadoService.obtenerChofer(authentication);

        if (!choferAutenticado.getId().equals(id)) {
                throw new AccesoNoAutorizadoException(
                        "No tenés autorización para modificar la ubicación de otro chofer"
                );
        }

        Chofer chofer = choferService.actualizarUbicacion(
                choferAutenticado.getId(),
                request.getLatitud(),
                request.getLongitud()
        );

        return ResponseEntity.ok(chofer);
    }

    @PutMapping("/{id}/estado")
    public ResponseEntity<Chofer> cambiarEstado(
            @PathVariable Long id,
            @Valid @RequestBody CambiarEstadoChoferRequest request,
            Authentication authentication) {

        Chofer choferAutenticado = usuarioAutenticadoService.obtenerChofer(authentication);

        if (!choferAutenticado.getId().equals(id)) {
                throw new AccesoNoAutorizadoException(
                        "No tenés autorización para modificar el estado de otro chofer"
                );
        }

        Chofer chofer = choferService.cambiarEstado(
                choferAutenticado.getId(),
                request.getEstado()
        );

        return ResponseEntity.ok(chofer);
    }

    @GetMapping("/{id}/ofertas")
    public ResponseEntity<List<OfertaChoferResponse>> obtenerOfertasPendientes(
            @PathVariable Long id,
            Authentication authentication) {

        Chofer choferAutenticado = usuarioAutenticadoService.obtenerChofer(authentication);

        if (!choferAutenticado.getId().equals(id)) {
                throw new AccesoNoAutorizadoException(
                        "No tenés autorización para consultar las ofertas de otro chofer"
                );
        }

        return ResponseEntity.ok(
                ofertaViajeService.listarOfertasPendientesResponsePorChofer(choferAutenticado.getId())
        );
    }

    @PostMapping("/{id}/ofertas/{ofertaId}/aceptar")
    public ResponseEntity<Void> aceptarOferta(
            @PathVariable Long id,
            @PathVariable Long ofertaId,
            Authentication authentication) {

        Chofer choferAutenticado =
                usuarioAutenticadoService.obtenerChofer(authentication);

        if (!choferAutenticado.getId().equals(id)) {
            throw new AccesoNoAutorizadoException(
                    "No tenés autorización para aceptar ofertas de otro chofer"
            );
        }

        ofertaViajeService.aceptarOferta(
                ofertaId,
                choferAutenticado.getId()
        );

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/ofertas/{ofertaId}/rechazar")
    public ResponseEntity<Void> rechazarOferta(
            @PathVariable Long id,
            @PathVariable Long ofertaId,
            Authentication authentication) {

        Chofer choferAutenticado =
                usuarioAutenticadoService.obtenerChofer(authentication);

        if (!choferAutenticado.getId().equals(id)) {
            throw new AccesoNoAutorizadoException(
                    "No tenés autorización para rechazar ofertas de otro chofer"
            );
        }

        ofertaViajeService.rechazarOferta(
                ofertaId,
                choferAutenticado.getId()
        );

        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/restablecer-password")
    public ResponseEntity<Void> restablecerPassword(
            @PathVariable Long id,
            @Valid @RequestBody RestablecerPasswordRequest request) {

        choferService.restablecerPassword(id, request);

        return ResponseEntity.noContent().build();
    }
}
