# Belmonte SpA - Microservicio de Conductores (ms-conductores)

[![CI](https://github.com/BelmonteSPA/ms-conductores/actions/workflows/ci.yml/badge.svg)](https://github.com/BelmonteSPA/ms-conductores/actions/workflows/ci.yml)

Guarda la ficha de cada conductor y decide quién puede recibir viajes. No depende de otros microservicios, pero otros
dependen de él: `ms-viajes` lo consulta para asignar un viaje, y `ms-vehiculos` para asignar un vehículo y para verificar
el código QR.

Los datos del vehículo (patente, modelo y capacidad) viven solo en
[ms-vehiculos](https://github.com/BelmonteSPA/ms-vehiculos).

## Tecnologías

- Java 25 / Spring Boot 4.0.6
- MySQL + Spring Data JPA, migraciones con Flyway
- Spring Cloud (cliente Eureka, desactivado por ahora)
- JUnit 5, MockMvc, Mockito y H2 para las pruebas

## Reglas de negocio

- El email y la licencia son únicos. El email se guarda en minúsculas, igual que en `ms-auth`.
- **Activo:** el conductor está habilitado en la empresa. **Disponible:** puede recibir viajes en este momento (por
  ejemplo, no está de vacaciones). Para asignarle un viaje debe cumplir las dos.
- Una ficha no se borra: `DELETE` suspende al conductor, porque sus viajes y reclamos la siguen necesitando.
- Si dos administradores cambian la misma ficha a la vez, gana el primero y el otro recibe 409 (bloqueo optimista con
  `@Version`).

## Endpoints (`/api/v1/conductores`)

Puerto: `8083`. Desde la app se llega siempre por el api-gateway (`8090`).

| Método | Ruta | Quién | Descripción |
|---|---|---|---|
| GET | `/` | Administrador | Lista todos los conductores |
| GET | `/activos` | Administrador | Conductores activos |
| GET | `/disponibles` | Administrador | Conductores activos y disponibles |
| GET | `/{id}` | Ese conductor o administrador | Ficha completa |
| GET | `/{id}` | Otros microservicios, sin sesión | Solo id, nombre, teléfono y si está activo |
| GET | `/{id}/validar` | Otros microservicios | `true` si está activo y disponible |
| POST | `/` | Administrador | Registra un conductor (nace activo y disponible) |
| PUT | `/{id}` | Administrador | Edita la ficha (conserva estado y disponibilidad) |
| PATCH | `/{id}/estado` | Administrador | Habilita o suspende: `{"activo": false}` |
| PATCH | `/{id}/disponibilidad` | Administrador | `{"disponible": false}` |
| DELETE | `/{id}` | Administrador | Suspende y conserva la ficha |

Ejemplo de `POST`:

```json
{
  "nombre": "Carlos Prueba",
  "email": "carlos@ejemplo.test",
  "telefono": "+56 9 5555 3000",
  "numeroLicencia": "LIC-12345678"
}
```

## Seguridad

**Cada conductor ve solo su ficha.** El api-gateway valida el JWT, descarta las cabeceras `X-User-*` que envíe el cliente
y pone las del token. Este servicio las lee y vuelve a comprobar el rol y el id. Antes, un conductor podía ver el email,
el teléfono y la licencia de otro cambiando el id.

**Los otros microservicios reciben lo mínimo.** Llaman directo, sin pasar por el gateway, y obtienen solo el nombre, el
teléfono y si está activo. El email y la licencia no salen de aquí.

**Una suspensión no se pierde.** Antes, si un administrador suspendía a un conductor mientras otro editaba su ficha, el
conductor quedaba habilitado de nuevo. Además, `PATCH /estado` alternaba el valor, así que suspenderlo dos veces lo
habilitaba. Ahora recibe el valor final y `@Version` rechaza el cambio que llega tarde.

**Límite conocido:** el servicio confía en las cabeceras del gateway, así que el puerto 8083 no se debe publicar en un
entorno real.

## Errores

| Código | Cuándo |
|---|---|
| 400 | Datos inválidos o falta el cuerpo de la petición |
| 401 | La petición no trae los datos del usuario |
| 403 | La acción es del administrador, o la ficha es de otro conductor |
| 404 | El conductor no existe |
| 409 | Email o licencia repetidos, o cambio simultáneo |

## Ejecutar

1. Iniciar MySQL (la base `db_conductores` se crea sola).
2. En Windows, `.\mvnw.cmd spring-boot:run`. En Linux o Mac, `./mvnw spring-boot:run`.

El perfil `dev` carga 20 conductores inventados si la tabla está vacía. Sus ids calzan con los datos de ejemplo de
`ms-auth`, `ms-vehiculos` y `ms-viajes`.

Variables opcionales: `DB_URL`, `DB_USER` y `DB_PASSWORD`.

## Pruebas

`.\mvnw.cmd verify` corre 25 pruebas y no necesita MySQL: usa H2 en memoria con las mismas migraciones de Flyway. Cubren
los permisos de cada rol, los datos que reciben los otros servicios, los registros repetidos, las suspensiones y los
cambios simultáneos.
