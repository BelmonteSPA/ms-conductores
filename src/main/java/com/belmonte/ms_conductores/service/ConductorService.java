package com.belmonte.ms_conductores.service;

import com.belmonte.ms_conductores.dto.ConductorContactoDTO;
import com.belmonte.ms_conductores.dto.ConductorRequestDTO;
import com.belmonte.ms_conductores.dto.ConductorResponseDTO;
import com.belmonte.ms_conductores.exception.ConductorNoEncontradoException;
import com.belmonte.ms_conductores.exception.DatoDuplicadoException;
import com.belmonte.ms_conductores.model.Conductor;
import com.belmonte.ms_conductores.repository.ConductorRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ConductorService {
    private final ConductorRepository conductorRepository;

    @Autowired
    public ConductorService(ConductorRepository conductorRepository) {
        this.conductorRepository = conductorRepository;
    }

    //Mapeo Entidad -> ResponseDTO
    private ConductorResponseDTO mapToDTO(Conductor conductor) {
        return new ConductorResponseDTO(
                conductor.getIdConductor(),
                conductor.getNombre(),
                conductor.getEmail(),
                conductor.getTelefono(),
                conductor.getNumeroLicencia(),
                conductor.isDisponible(),
                conductor.isActivo()
        );
    }

    //Mapeo RequestDTO -> Entidad (nace activo y disponible)
    private Conductor mapToEntity(ConductorRequestDTO dto) {
        return new Conductor(
                null,
                dto.getNombre(),
                dto.getEmail(),
                dto.getTelefono(),
                dto.getNumeroLicencia(),
                true,
                true,
                null
        );
    }

    private Conductor buscarOFallar(Long id) {
        return conductorRepository
                .findById(id)
                .orElseThrow(() -> new ConductorNoEncontradoException(id));
    }

    //***CRUD***
    //GET /conductores
    public List<ConductorResponseDTO> mostrarConductores() {
        return conductorRepository
                .findAll()
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    //GET /conductores/id
    public ConductorResponseDTO mostrarPorId(Long id) {
        return mapToDTO(buscarOFallar(id));
    }

    //GET /conductores/id sin sesion  (lo llaman los otros microservicios)
    public ConductorContactoDTO mostrarContacto(Long id) {
        Conductor conductor = buscarOFallar(id);
        return new ConductorContactoDTO(
                conductor.getIdConductor(),
                conductor.getNombre(),
                conductor.getTelefono(),
                conductor.isActivo()
        );
    }

    //POST /conductores
    public ConductorResponseDTO save(ConductorRequestDTO dto) {
        if (conductorRepository.existsByEmail(dto.getEmail())) {
            throw new DatoDuplicadoException("email", dto.getEmail());
        }
        if (conductorRepository.existsByNumeroLicencia(dto.getNumeroLicencia())) {
            throw new DatoDuplicadoException("licencia", dto.getNumeroLicencia());
        }
        Conductor guardado = conductorRepository.save(mapToEntity(dto));
        log.info(">>> Conductor {} registrado correctamente", guardado.getIdConductor());
        return mapToDTO(guardado);
    }

    //PUT /conductores/id
    public ConductorResponseDTO editar(Long id, ConductorRequestDTO dto) {
        Conductor existente = buscarOFallar(id);

        //Si cambia un dato unico, no puede pertenecer a otro conductor
        if (!existente.getEmail().equalsIgnoreCase(dto.getEmail())
                && conductorRepository.existsByEmail(dto.getEmail())) {
            throw new DatoDuplicadoException("email", dto.getEmail());
        }
        if (!existente.getNumeroLicencia().equalsIgnoreCase(dto.getNumeroLicencia())
                && conductorRepository.existsByNumeroLicencia(dto.getNumeroLicencia())) {
            throw new DatoDuplicadoException("licencia", dto.getNumeroLicencia());
        }

        existente.setNombre(dto.getNombre());
        existente.setEmail(dto.getEmail());
        existente.setTelefono(dto.getTelefono());
        existente.setNumeroLicencia(dto.getNumeroLicencia());
        // activo y disponible no se tocan porque se manejan con PATCH
        return mapToDTO(conductorRepository.save(existente));
    }

    //DELETE /conductores/id
    //no borra la ficha: sus viajes, reclamos y vehiculo la siguen necesitando. Queda suspendido
    public void borrar(Long id) {
        cambiarEstado(id, false);
    }

    //***EXTRAS***
    //PATCH /conductores/id/estado
    //recibe el valor final: suspender dos veces lo deja suspendido, no lo vuelve a habilitar
    public ConductorResponseDTO cambiarEstado(Long id, boolean activo) {
        Conductor conductor = buscarOFallar(id);
        conductor.setActivo(activo);
        ConductorResponseDTO guardado = mapToDTO(conductorRepository.save(conductor));
        log.info(">>> Conductor {} queda {}", id, activo ? "activo" : "suspendido");
        return guardado;
    }

    //PATCH /conductores/id/disponibilidad
    public ConductorResponseDTO cambiarDisponibilidad(Long id, boolean disponible) {
        Conductor conductor = buscarOFallar(id);
        conductor.setDisponible(disponible);
        return mapToDTO(conductorRepository.save(conductor));
    }

    //GET /conductores/id/validar  (lo consume ms-viajes via Feign)
    //devuelve true si el conductor existe, esta activo y esta disponible
    public boolean validarConductor(Long id) {
        Conductor conductor = buscarOFallar(id);
        return conductor.isActivo() && conductor.isDisponible();
    }

    //GET /conductores/activos
    public List<ConductorResponseDTO> mostrarActivos() {
        return conductorRepository
                .findByActivoTrue()
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    //GET /conductores/disponibles
    public List<ConductorResponseDTO> mostrarDisponibles() {
        return conductorRepository
                .findByActivoTrueAndDisponibleTrue()
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }
}
