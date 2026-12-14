package com.unsa.taxis.exception;

public class DniChoferDuplicadoException extends RuntimeException {

    public DniChoferDuplicadoException(String dni) {
        super("Ya existe un chofer o usuario registrado con ese DNI.");
    }
}