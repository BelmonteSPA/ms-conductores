package com.belmonte.ms_conductores.security;

import com.belmonte.ms_conductores.exception.AccesoDenegadoException;

//Usuario que hace la peticion, segun las cabeceras que pone el api-gateway despues de validar el token.
//idReferencia: id del pasajero o conductor en su microservicio (null para el administrador)
public record UsuarioSesion(String rol, Long idReferencia) {

    public boolean esAdmin() {
        return "ADMIN".equals(rol);
    }

    public void exigirAdmin() {
        if (!esAdmin()) {
            throw new AccesoDenegadoException();
        }
    }

    //La ficha de un conductor la ven solo ese conductor y el administrador
    public void exigirConductor(Long idConductor) {
        boolean esElMismo = "CONDUCTOR".equals(rol) && idConductor.equals(idReferencia);
        if (!esAdmin() && !esElMismo) {
            throw new AccesoDenegadoException();
        }
    }
}
