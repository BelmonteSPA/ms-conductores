package com.belmonte.ms_conductores.controller;

import com.belmonte.ms_conductores.dto.ConductorContactoDTO;
import com.belmonte.ms_conductores.dto.ConductorRequestDTO;
import com.belmonte.ms_conductores.dto.ConductorResponseDTO;
import com.belmonte.ms_conductores.dto.DisponibilidadDTO;
import com.belmonte.ms_conductores.dto.EstadoDTO;
import com.belmonte.ms_conductores.security.UsuarioSesion;
import com.belmonte.ms_conductores.service.ConductorService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

//Cada metodo comprueba quien llama. Sin sesion solo se responde lo que piden los otros microservicios,
//que llaman directo: el api-gateway siempre envia la cabecera X-User-Rol
@RestController
@RequestMapping("/api/v1/conductores")
public class ConductorController {
    private final ConductorService conductorService;

    @Autowired
    public ConductorController(ConductorService conductorService) {
        this.conductorService = conductorService;
    }

    //***CRUD***
    //GET /conductores
    @GetMapping
    public ResponseEntity<List<ConductorResponseDTO>> getTodos(UsuarioSesion usuario) {
        usuario.exigirAdmin();
        return ResponseEntity.ok(conductorService.mostrarConductores());
    }

    //GET /conductores/id  (ficha completa: solo ese conductor o el administrador; 404 si no existe)
    @GetMapping("{id}")
    public ResponseEntity<ConductorResponseDTO> getPorId(@PathVariable Long id, UsuarioSesion usuario) {
        usuario.exigirConductor(id);
        return ResponseEntity.ok(conductorService.mostrarPorId(id));
    }

    //GET /conductores/id  sin sesion: lo llaman ms-viajes y ms-vehiculos, y reciben solo los datos de contacto
    @GetMapping(value = "{id}", headers = "!X-User-Rol")
    public ResponseEntity<ConductorContactoDTO> getContacto(@PathVariable Long id) {
        return ResponseEntity.ok(conductorService.mostrarContacto(id));
    }

    //POST /conductores  (400 si hay errores de validacion, 409 si email/licencia ya existen)
    @PostMapping
    public ResponseEntity<ConductorResponseDTO> postConductor(
            @Valid @RequestBody ConductorRequestDTO dto,
            UsuarioSesion usuario
    ) {
        usuario.exigirAdmin();
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(conductorService.save(dto));
    }

    //PUT /conductores/id  (preserva activo y disponible)
    @PutMapping("{id}")
    public ResponseEntity<ConductorResponseDTO> putConductor(
            @PathVariable Long id,
            @Valid @RequestBody ConductorRequestDTO dto,
            UsuarioSesion usuario
    ) {
        usuario.exigirAdmin();
        return ResponseEntity.ok(conductorService.editar(id, dto));
    }

    //DELETE /conductores/id  (lo suspende; la ficha se conserva para el historial)
    @DeleteMapping("{id}")
    public ResponseEntity<Void> deleteConductor(@PathVariable Long id, UsuarioSesion usuario) {
        usuario.exigirAdmin();
        conductorService.borrar(id);
        return ResponseEntity.noContent().build();
    }

    //***EXTRAS***
    //PATCH /conductores/id/estado  body: {"activo": false}
    @PatchMapping("{id}/estado")
    public ResponseEntity<ConductorResponseDTO> patchEstado(
            @PathVariable Long id,
            @Valid @RequestBody EstadoDTO dto,
            UsuarioSesion usuario
    ) {
        usuario.exigirAdmin();
        return ResponseEntity.ok(conductorService.cambiarEstado(id, dto.getActivo()));
    }

    //PATCH /conductores/id/disponibilidad  body: {"disponible": false}
    @PatchMapping("{id}/disponibilidad")
    public ResponseEntity<ConductorResponseDTO> patchDisponibilidad(
            @PathVariable Long id,
            @Valid @RequestBody DisponibilidadDTO dto,
            UsuarioSesion usuario
    ) {
        usuario.exigirAdmin();
        return ResponseEntity.ok(conductorService.cambiarDisponibilidad(id, dto.getDisponible()));
    }

    //GET /conductores/id/validar
    //devuelve true si existe, esta activo y disponible (lo llama ms-viajes, sin sesion)
    @GetMapping("{id}/validar")
    public ResponseEntity<Boolean> validar(@PathVariable Long id) {
        return ResponseEntity.ok(conductorService.validarConductor(id));
    }

    //GET /conductores/activos
    @GetMapping("activos")
    public ResponseEntity<List<ConductorResponseDTO>> getActivos(UsuarioSesion usuario) {
        usuario.exigirAdmin();
        return ResponseEntity.ok(conductorService.mostrarActivos());
    }

    //GET /conductores/disponibles
    @GetMapping("disponibles")
    public ResponseEntity<List<ConductorResponseDTO>> getDisponibles(UsuarioSesion usuario) {
        usuario.exigirAdmin();
        return ResponseEntity.ok(conductorService.mostrarDisponibles());
    }
}
