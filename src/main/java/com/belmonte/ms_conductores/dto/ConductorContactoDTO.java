package com.belmonte.ms_conductores.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

//lo minimo que necesitan los otros microservicios: ni email ni licencia
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConductorContactoDTO {

    private Long id;
    private String nombre;
    private String telefono;
    private boolean activo;
}
