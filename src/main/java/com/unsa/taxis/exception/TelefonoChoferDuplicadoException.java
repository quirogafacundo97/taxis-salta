package com.unsa.taxis.exception;

public class TelefonoChoferDuplicadoException extends RuntimeException {

    public TelefonoChoferDuplicadoException(String telefono) {
        super("Ya existe un chofer registrado con ese teléfono.");
    }
}
