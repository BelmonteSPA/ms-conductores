package com.belmonte.ms_conductores.exception;

//se usa para email y numero de licencia repetidos
public class DatoDuplicadoException extends RuntimeException {

    public DatoDuplicadoException(String campo, String valor) {
        super("Ya existe un conductor registrado con " + campo + ": " + valor);
    }
}
