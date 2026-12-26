package com.belmonte.ms_conductores.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Locale;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConductorRequestDTO {

    //id no se incluye porque la base de datos lo genera

    //activo y disponible no se incluyen porque se manejan con PATCH

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 150, message = "El nombre no puede superar los 150 caracteres")
    private String nombre;

    @NotBlank(message = "El email es obligatorio")
    @Email(message = "El email no tiene un formato valido")
    @Size(max = 150, message = "El email no puede superar los 150 caracteres")
    private String email;

    //acepta espacios entre los numeros: +56 9 5555 2001
    @Pattern(
            regexp = "^$|^\\+?[0-9]( ?[0-9]){7,14}$",
            message = "El telefono debe tener entre 8 y 15 digitos (puede iniciar con + y llevar espacios)"
    )
    @Size(max = 20, message = "El telefono no puede superar los 20 caracteres")
    private String telefono;

    @NotBlank(message = "El numero de licencia es obligatorio")
    @Size(max = 20, message = "El numero de licencia no puede superar los 20 caracteres")
    private String numeroLicencia;

    //ms-auth guarda los emails en minusculas: aqui igual, para que siempre coincidan
    public String getEmail() {
        return email == null ? null : email.toLowerCase(Locale.ROOT);
    }
}
