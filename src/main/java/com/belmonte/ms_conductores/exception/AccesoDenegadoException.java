package com.belmonte.ms_conductores.exception;

public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException() {
        super("No tienes permisos para realizar esta accion");
    }
}
