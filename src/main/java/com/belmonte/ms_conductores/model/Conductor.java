package com.belmonte.ms_conductores.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "conductores")
public class Conductor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_conductor")
    private Long idConductor;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(nullable = false, length = 150, unique = true)
    private String email;

    @Column(length = 20)
    private String telefono;

    @Column(name = "numero_licencia", nullable = false, length = 20, unique = true)
    private String numeroLicencia;

    //true = puede recibir viajes (lo cambia el administrador, ej: vacaciones; ms-viajes solo lo consulta)
    @Column(nullable = false)
    private boolean disponible = true;

    //true = conductor habilitado en el sistema
    @Column(nullable = false)
    private boolean activo = true;

    //lo maneja Hibernate: sube en cada cambio y, si otra persona guardo antes, rechaza el nuestro
    @Version
    @Column(nullable = false)
    private Long version;

}
