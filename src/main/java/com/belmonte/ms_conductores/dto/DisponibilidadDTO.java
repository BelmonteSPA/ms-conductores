package com.belmonte.ms_conductores.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

//true = puede recibir viajes, false = no por ahora (ej: vacaciones)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DisponibilidadDTO {

    @NotNull(message = "Indica si el conductor queda disponible (true o false)")
    private Boolean disponible;
}
