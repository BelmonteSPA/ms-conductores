package com.belmonte.ms_conductores.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

//true = habilitado, false = suspendido
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EstadoDTO {

    @NotNull(message = "Indica si el conductor queda activo (true o false)")
    private Boolean activo;
}
