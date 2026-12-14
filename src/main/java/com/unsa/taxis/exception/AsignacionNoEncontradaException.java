package com.unsa.taxis.exception;

public class AsignacionNoEncontradaException extends RuntimeException {

    public AsignacionNoEncontradaException(Long id) {
        super("No se encontró la asignación con id: " + id);
    }
}
