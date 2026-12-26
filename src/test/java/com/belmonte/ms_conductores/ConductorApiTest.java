package com.belmonte.ms_conductores;

import com.belmonte.ms_conductores.model.Conductor;
import com.belmonte.ms_conductores.repository.ConductorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Optional;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

//Prueba la API completa (controlador, servicio y base de datos) con las cabeceras que pone el gateway
@SpringBootTest
@AutoConfigureMockMvc
class ConductorApiTest {
    private static final String URL = "/api/v1/conductores";

    @Autowired
    private MockMvc mockMvc;

    //la base de datos es real; se espia para simular que otra persona actua en el mismo momento
    @MockitoSpyBean
    private ConductorRepository repository;

    @Autowired
    private JdbcTemplate jdbc;

    private Long juan;
    private Long pedro;

    @BeforeEach
    void cargarDatos() {
        repository.deleteAll();
        juan = guardar("Juan", "juan@ejemplo.test", "LIC-1");
        pedro = guardar("Pedro", "pedro@ejemplo.test", "LIC-2");
    }

    private Long guardar(String nombre, String email, String licencia) {
        return repository.save(new Conductor(null, nombre, email, "+56 9 5555 2001", licencia, true, true, null))
                .getIdConductor();
    }

    private boolean estaActivo(Long id) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT activo FROM conductores WHERE id_conductor = ?", Boolean.class, id));
    }

    private MockHttpServletRequestBuilder como(String rol, Long idReferencia, MockHttpServletRequestBuilder peticion) {
        peticion.header("X-User-Rol", rol);
        if (idReferencia != null) {
            peticion.header("X-User-Ref", idReferencia);
        }
        return peticion;
    }

    private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder peticion, String json) {
        return como("ADMIN", null, peticion.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String ficha(String nombre, String email, String telefono, String licencia) {
        return """
                {"nombre": "%s", "email": "%s", "telefono": "%s", "numeroLicencia": "%s"}
                """.formatted(nombre, email, telefono, licencia);
    }

    //---------- Quien puede hacer que ----------

    @ParameterizedTest(name = "{0} {1} es solo del administrador")
    @CsvSource({
            "GET, ''", "GET, /activos", "GET, /disponibles", "POST, ''",
            "PUT, /1", "DELETE, /1", "PATCH, /1/estado", "PATCH, /1/disponibilidad"
    })
    void soloAdministrador(String metodo, String ruta) throws Exception {
        //el cuerpo sirve para todos los metodos: cada uno lee solo sus campos
        String json = """
                {"nombre": "X", "email": "x@ejemplo.test", "numeroLicencia": "X", "activo": false, "disponible": false}
                """;
        for (String rol : new String[]{"PASAJERO", "CONDUCTOR"}) {
            mockMvc.perform(como(rol, 1L, request(HttpMethod.valueOf(metodo), URL + ruta)
                            .contentType(MediaType.APPLICATION_JSON).content(json)))
                    .andExpect(status().isForbidden());
        }
        mockMvc.perform(request(HttpMethod.valueOf(metodo), URL + ruta)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("El conductor ve su ficha completa, pero no la de otro")
    void fichaPropia() throws Exception {
        String ruta = URL + "/" + juan;
        mockMvc.perform(como("CONDUCTOR", juan, get(ruta)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroLicencia").value("LIC-1"));
        mockMvc.perform(como("ADMIN", null, get(ruta))).andExpect(status().isOk());
        mockMvc.perform(como("CONDUCTOR", pedro, get(ruta))).andExpect(status().isForbidden());
        //mismo id, distinto rol
        mockMvc.perform(como("PASAJERO", juan, get(ruta))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Los otros microservicios reciben solo el contacto, sin email ni licencia")
    void contactoParaOtrosServicios() throws Exception {
        mockMvc.perform(get(URL + "/" + juan))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(juan))
                .andExpect(jsonPath("$.nombre").value("Juan"))
                .andExpect(jsonPath("$.telefono").value("+56 9 5555 2001"))
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.length()").value(4));
        mockMvc.perform(get(URL + "/999999")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("ms-viajes solo puede asignar a un conductor activo y disponible")
    void validar() throws Exception {
        mockMvc.perform(get(URL + "/" + juan + "/validar")).andExpect(content().string("true"));

        mockMvc.perform(admin(patch(URL + "/" + juan + "/disponibilidad"), "{\"disponible\": false}"));
        mockMvc.perform(get(URL + "/" + juan + "/validar")).andExpect(content().string("false"));

        mockMvc.perform(admin(patch(URL + "/" + pedro + "/estado"), "{\"activo\": false}"));
        mockMvc.perform(get(URL + "/" + pedro + "/validar")).andExpect(content().string("false"));

        mockMvc.perform(get(URL + "/999999/validar")).andExpect(status().isNotFound());
    }

    //---------- Registrar y editar ----------

    @Test
    @DisplayName("Un conductor nace activo y disponible, con el email en minusculas")
    void registrar() throws Exception {
        mockMvc.perform(admin(post(URL), ficha("Carla", "Carla@Ejemplo.test", "+56955552003", "LIC-3")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("carla@ejemplo.test"))
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.disponible").value(true));
    }

    @Test
    @DisplayName("409 si el email o la licencia ya son de otro conductor")
    void datosRepetidos() throws Exception {
        mockMvc.perform(admin(post(URL), ficha("Otro", "JUAN@ejemplo.test", "", "LIC-3"))).andExpect(status().isConflict());
        mockMvc.perform(admin(post(URL), ficha("Otro", "otro@ejemplo.test", "", "LIC-1"))).andExpect(status().isConflict());
        mockMvc.perform(admin(put(URL + "/" + pedro), ficha("Pedro", "juan@ejemplo.test", "", "LIC-2")))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Dos registros a la vez con el mismo email: el segundo recibe 409 y no un error 500")
    void registroSimultaneo() throws Exception {
        //la otra peticion todavia no se ve al revisar, pero ya esta guardada al insertar
        doReturn(false).when(repository).existsByEmail(any());

        mockMvc.perform(admin(post(URL), ficha("Otro", "juan@ejemplo.test", "", "LIC-3"))).andExpect(status().isConflict());
        assertEquals(2, repository.count());
    }

    @Test
    @DisplayName("Una ficha se puede abrir y guardar sin cambiar nada")
    void guardarSinCambios() throws Exception {
        String actual = mockMvc.perform(como("ADMIN", null, get(URL + "/" + juan)))
                .andReturn().getResponse().getContentAsString();
        mockMvc.perform(admin(put(URL + "/" + juan), actual))
                .andExpect(status().isOk())
                .andExpect(content().json(actual));
    }

    @ParameterizedTest(name = "Telefono no valido: \"{0}\"")
    @ValueSource(strings = {"1234567", "+56 9 abcd 2001", "+56  9 5555 2001", "+5 6 9 5 5 5 5 2 0 0 1 1"})
    void telefonoInvalido(String telefono) throws Exception {
        mockMvc.perform(admin(post(URL), ficha("Carla", "carla@ejemplo.test", telefono, "LIC-3")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.telefono").exists());
    }

    //---------- Suspender ----------

    @Test
    @DisplayName("Suspender dos veces lo deja suspendido, no lo vuelve a habilitar")
    void suspenderDosVeces() throws Exception {
        for (int i = 0; i < 2; i++) {
            mockMvc.perform(admin(patch(URL + "/" + juan + "/estado"), "{\"activo\": false}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.activo").value(false));
        }
        mockMvc.perform(como("ADMIN", null, get(URL + "/activos"))).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @DisplayName("Si lo suspenden mientras otro administrador edita su ficha, sigue suspendido")
    void suspenderMientrasOtroEdita() throws Exception {
        //la edicion ya leyo la ficha (activo) y, antes de que guarde, otro administrador lo suspende
        Conductor leidoAntes = repository.findById(juan).orElseThrow();
        jdbc.update("UPDATE conductores SET activo = FALSE, version = version + 1 WHERE id_conductor = ?", juan);
        doReturn(Optional.of(leidoAntes)).when(repository).findById(juan);

        mockMvc.perform(admin(put(URL + "/" + juan), ficha("Juan Perez", "juan@ejemplo.test", "", "LIC-1")))
                .andExpect(status().isConflict());
        assertFalse(estaActivo(juan));
    }

    @Test
    @DisplayName("DELETE lo suspende y conserva la ficha para el historial")
    void borrarConservaLaFicha() throws Exception {
        mockMvc.perform(como("ADMIN", null, delete(URL + "/" + juan))).andExpect(status().isNoContent());
        assertFalse(estaActivo(juan));
        mockMvc.perform(get(URL + "/" + juan)).andExpect(jsonPath("$.nombre").value("Juan"));
        mockMvc.perform(como("ADMIN", null, delete(URL + "/999999"))).andExpect(status().isNotFound());
    }

    @ParameterizedTest(name = "400 si el cuerpo es: {0}")
    @ValueSource(strings = {"", "{}", "{\"activo\": \"quizas\"}"})
    void estadoSinValor(String json) throws Exception {
        mockMvc.perform(admin(patch(URL + "/" + juan + "/estado"), json)).andExpect(status().isBadRequest());
        assertTrue(estaActivo(juan));
    }
}
