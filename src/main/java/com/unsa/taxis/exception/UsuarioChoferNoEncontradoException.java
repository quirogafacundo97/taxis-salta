package com.unsa.taxis.exception;

public class UsuarioChoferNoEncontradoException extends RuntimeException {

    public UsuarioChoferNoEncontradoException(Long choferId) {
        super("El chofer con id " + choferId + " no tiene un usuario asociado");
    }
}