package com.unsa.taxis.exception;

import com.unsa.taxis.dto.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ViajeNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> manejarViajeNoEncontrado(
            ViajeNoEncontradoException ex) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.NOT_FOUND.value(),
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(error);
    }

    @ExceptionHandler(SeguimientoViajeNoDisponibleException.class)
    public ResponseEntity<ErrorResponse> manejarSeguimientoViajeNoDisponible(
                SeguimientoViajeNoDisponibleException ex) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.NOT_FOUND.value(),
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(error);
    }

    @ExceptionHandler(OfertaNoEncontradaException.class)
    public ResponseEntity<ErrorResponse> manejarOfertaNoEncontrada(
            OfertaNoEncontradaException ex) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.NOT_FOUND.value(),
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(error);
    }

    @ExceptionHandler(ChoferNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> manejarChoferNoEncontrado(
            ChoferNoEncontradoException ex) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.NOT_FOUND.value(),
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(error);
    }

    @ExceptionHandler(TransicionEstadoViajeException.class)
    public ResponseEntity<ErrorResponse> manejarTransicionEstadoViaje(
            TransicionEstadoViajeException ex) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(error);
    }

    
    @ExceptionHandler(TokenSolicitudViajeInvalidoException.class)
    public ResponseEntity<ErrorResponse> manejarTokenSolicitudViajeInvalido(
            TokenSolicitudViajeInvalidoException ex) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(error);
    }


    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> manejarErrorValidacion(
            MethodArgumentNotValidException ex) {

        String mensaje = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": "
                        + error.getDefaultMessage())
                .distinct()
                .collect(Collectors.joining("; "));

        ErrorResponse error = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                "La solicitud contiene datos inválidos: " + mensaje
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(error);
    }

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<ErrorResponse> manejarCredencialesInvalidas(
            CredencialesInvalidasException ex) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.UNAUTHORIZED.value(),
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(error);
    }

    @ExceptionHandler(AccesoNoAutorizadoException.class)
    public ResponseEntity<ErrorResponse> manejarAccesoNoAutorizado(
                AccesoNoAutorizadoException ex) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.FORBIDDEN.value(),
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(error);
    }

    @ExceptionHandler(NuevaPasswordNoCoincideException.class)
    public ResponseEntity<ErrorResponse> manejarNuevaPasswordNoCoincide(
                NuevaPasswordNoCoincideException ex) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(error);
    }

    @ExceptionHandler(PropietarioNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> manejarPropietarioNoEncontrado(
            PropietarioNoEncontradoException ex) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.NOT_FOUND.value(),
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(error);
    }

    @ExceptionHandler(DniPropietarioDuplicadoException.class)
    public ResponseEntity<ErrorResponse> manejarDniPropietarioDuplicado(
            DniPropietarioDuplicadoException ex) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.CONFLICT.value(),
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(error);
    }

    @ExceptionHandler(DniChoferDuplicadoException.class)
    public ResponseEntity<ErrorResponse> manejarDniChoferDuplicado(
            DniChoferDuplicadoException ex) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.CONFLICT.value(),
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(error);
    }

    @ExceptionHandler(TelefonoChoferDuplicadoException.class)
    public ResponseEntity<ErrorResponse> manejarTelefonoChoferDuplicado(
            TelefonoChoferDuplicadoException ex) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.CONFLICT.value(),
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(error);
    }

    @ExceptionHandler(VehiculoNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> manejarVehiculoNoEncontrado(
            VehiculoNoEncontradoException ex) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.NOT_FOUND.value(),
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(error);
    }

    @ExceptionHandler(PatenteVehiculoDuplicadaException.class)
    public ResponseEntity<ErrorResponse> manejarPatenteVehiculoDuplicada(
            PatenteVehiculoDuplicadaException ex) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.CONFLICT.value(),
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(error);
    }

    @ExceptionHandler(LicenciaVehiculoDuplicadaException.class)
    public ResponseEntity<ErrorResponse> manejarLicenciaVehiculoDuplicada(
            LicenciaVehiculoDuplicadaException ex) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.CONFLICT.value(),
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(error);
    }

    @ExceptionHandler(NroRelojFullmarDuplicadoException.class)
    public ResponseEntity<ErrorResponse> manejarNroRelojFullmarDuplicado(
            NroRelojFullmarDuplicadoException ex) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.CONFLICT.value(),
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(error);
    }

    @ExceptionHandler(ConflictoAsignacionException.class)
    public ResponseEntity<ErrorResponse> manejarConflictoAsignacion(
            ConflictoAsignacionException ex) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.CONFLICT.value(),
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(error);
    }


    @ExceptionHandler(AsignacionNoEncontradaException.class)
    public ResponseEntity<ErrorResponse> manejarAsignacionNoEncontrada(
            AsignacionNoEncontradaException ex) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.NOT_FOUND.value(),
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(error);
    }


    @ExceptionHandler(ConflictoTarifaException.class)
    public ResponseEntity<ErrorResponse> manejarConflictoTarifa(
            ConflictoTarifaException ex) {

        ErrorResponse error = new ErrorResponse(
                HttpStatus.CONFLICT.value(),
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(error);
    }

    @ExceptionHandler(UsuarioChoferNoEncontradoException.class)
    public ResponseEntity<Map<String, String>> manejarUsuarioChoferNoEncontrado(
            UsuarioChoferNoEncontradoException ex) {

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("mensaje", ex.getMessage()));
    }

}