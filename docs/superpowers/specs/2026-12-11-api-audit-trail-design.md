# SIGIR: bitácora persistente de accesos y cambios

**Estado:** Diseño aprobado; migraciones ajustadas para H2 y PostgreSQL
**Fecha:** 2026-12-11

## Contexto

SIGIR ya autentica usuarios desde PostgreSQL y expone operaciones para cuentas, incidentes, entidades y reportes. `historial_estados` conserva transiciones de incidentes, pero no existe una bitácora general de accesos y escrituras. La vista `auditoria.html` contiene registros de ejemplo y no consulta una fuente persistente.

El diseño cubre los eventos originados por SIGIR. No pretende detectar cambios ejecutados directamente en PostgreSQL ni por servicios externos.

## Objetivos

- Registrar de forma persistente los inicios de sesión exitosos y fallidos y las escrituras de negocio realizadas por SIGIR.
- Mantener una bitácora append-only consultable desde la vista de auditoría.
- Evitar que una operación de escritura tenga éxito si no se pudo guardar su evento correspondiente.
- Distinguir los datos de muestra de los eventos reales persistidos y no emitir afirmaciones de certificación o validez externa.
- No guardar contraseñas, tokens, cuerpos HTTP completos ni otros secretos.

## Alcance

### Eventos incluidos

- `LOGIN_SUCCESS`, `LOGIN_FAILURE` y `LOGOUT`.
- `PASSWORD_CHANGED` y `USER_CREATED`.
- `INCIDENT_CREATED`, `INCIDENT_AUTO_CREATED`, `INCIDENT_CATEGORY_CREATED` y `INCIDENT_STATUS_CHANGED`.
- `ENTITY_CREATED` y `SFT_REPORT_GENERATED`.
- Registrar `INCIDENT_CATEGORY_CREATED` solo cuando el flujo automático cree internamente una categoría de incidente.

Las operaciones automáticas de telemetría que crean incidentes se atribuyen a `SISTEMA_TELEMETRIA_DAEMON`. Las autenticaciones fallidas conservan el correo normalizado intentado, aunque no corresponda a una cuenta existente.

### Fuera de alcance

- Cambios hechos por SQL manual, seeds, migraciones de datos u otros servicios.
- Lecturas ordinarias de datos y fallos de validación que no produzcan escrituras.
- Recuperación de contraseña, retención automática o integración con un SIEM.

## Arquitectura

1. Añadir una tabla `audit_events` con migración portable para H2 y PostgreSQL, y un `AuditEventService` para persistir eventos estructurados. Aplicar el trigger append-only en una migración PostgreSQL específica.
2. Invocar la auditoría explícitamente desde los puntos de escritura existentes, con actor, acción, resultado y recurso conocidos. Mantener `historial_estados` como historial específico de transiciones de incidentes.
3. En las mutaciones de negocio, guardar el evento en la misma transacción que el cambio: si la auditoría falla, la operación completa se revierte.
4. Registrar intentos de login en una transacción independiente, también cuando las credenciales sean incorrectas. Si no se puede persistir la auditoría, no se crea una sesión y la API devuelve un error de servidor sin revelar detalles de autenticación.
5. En logout, invalidar siempre la sesión aunque falle la escritura del evento; informar el fallo y registrarlo en el servidor para no mantener una sesión activa por un problema de auditoría.
6. Exponer una API de consulta paginada y conectar la pantalla de auditoría a ella.

No usar interceptores/AOP como mecanismo principal: el registro explícito en servicios conserva el contexto de actor, resultado y recurso, y permite compartir la transacción con la escritura de negocio.

## Modelo de datos

La migración Flyway añadirá `audit_events` con:

| Campo | Uso |
| --- | --- |
| `id` | Identificador generado |
| `occurred_at` | Fecha y hora `TIMESTAMPTZ` |
| `event_type` | Tipo de evento de la lista aprobada |
| `outcome` | Resultado, por ejemplo `SUCCESS` o `FAILURE` |
| `actor_identifier` | Correo del usuario o identificador del proceso del sistema |
| `actor_role` | Rol del usuario al momento del evento, cuando se conozca |
| `resource_type` / `resource_id` | Tipo e identificador del recurso afectado, cuando aplique |
| `source_ip` | IP del cliente solo para eventos de autenticación |
| `details` | Metadatos estructurados y permitidos; nunca el cuerpo completo de la solicitud |

Añadir índices para fecha, actor y tipo de evento. No crear una clave foránea al usuario: la bitácora debe conservar el identificador histórico aunque una cuenta deje de existir.

La base PostgreSQL rechazará `UPDATE` y `DELETE` sobre `audit_events` mediante un trigger. La migración de tabla e índices será portable para que la prueba de Flyway existente con H2 en modo PostgreSQL siga funcionando; el trigger se instalará desde `db/vendor/postgresql`, fuera de la raíz recursiva de migraciones comunes, para que H2 no intente ejecutarlo. La configuración PostgreSQL cargará `classpath:db/migration` y `classpath:db/vendor/postgresql`; los perfiles H2 cargarán solo `classpath:db/migration`. Esto proporciona protección append-only frente a la aplicación, no inmutabilidad frente a administradores con privilegios para alterar el esquema o eliminar datos.

## Privacidad y retención

- Guardar IP solo para `LOGIN_SUCCESS`, `LOGIN_FAILURE` y `LOGOUT`.
- No leer `X-Forwarded-For` salvo que exista una configuración explícita de proxy de confianza; usar la dirección remota que entrega el servidor.
- Restringir la consulta de la bitácora a los roles `ADMIN` y `AUDITOR`.
- No borrar eventos automáticamente durante esta entrega. Definir una política de retención antes de cualquier despliegue de producción, dado que la tabla contendrá direcciones IP y correos.

## API y pantalla

Añadir `GET /api/v1/auditoria`, limitado a `ADMIN` y `AUDITOR`, con paginación (tamaño predeterminado 50, máximo 100), orden descendente por fecha y filtros por rango temporal, actor, tipo y resultado. La respuesta será un DTO con los campos permitidos, nunca datos de autenticación.

`auditoria.html` cargará los eventos persistidos y conservará búsqueda/filtros sobre los datos disponibles. Si el backend no responde, mostrará un estado de error o de carga; no presentará eventos ficticios como registros reales. Los ejemplos de diseño, si se conservan, deberán etiquetarse como demostración y no mezclarse con los resultados de la API.

## Migración

- Crear `V2__create_audit_events.sql` en `db/migration` con tabla e índices portables.
- Crear la migración PostgreSQL específica `V3__audit_events_append_only.sql` bajo `db/vendor/postgresql` para instalar el trigger que rechaza `UPDATE` y `DELETE`.
- Configurar Flyway para que PostgreSQL cargue `classpath:db/migration` y `classpath:db/vendor/postgresql`; los perfiles H2 cargan solo `classpath:db/migration`.
- Validar V2 y la preservación de tablas existentes con la prueba H2; validar el trigger con una prueba de integración PostgreSQL aislada, sin ejecutar migraciones contra la base persistente de SIGIR.
- No eliminar, truncar ni reescribir tablas existentes.
- Mantener alineado el esquema de referencia SQL y la documentación de base de datos.
- No aplicar la migración ni desplegarla automáticamente como parte de la implementación sin revisar el estado de la base persistente.

## Validación

- Pruebas de eventos de login correcto e incorrecto; asegurar que no se persistan contraseñas.
- Pruebas para cada tipo de escritura cubierto, incluido actor de sistema para incidentes automáticos.
- Verificar rollback de una mutación cuando falla la escritura de auditoría.
- Verificar que un login no establezca sesión si no puede guardarse su evento.
- Verificar que logout invalide la sesión aun si falla la auditoría.
- Verificar autorización de consulta para `ADMIN`/`AUDITOR` y rechazo para otros roles.
- Verificar paginación, filtros, orden, trigger append-only y ausencia de datos de ejemplo en respuestas reales.
- Verificar con PostgreSQL que el trigger rechaza `UPDATE` y `DELETE`; H2 solo valida las migraciones portables.
- Probar en navegador carga, filtros, estados vacíos y errores del backend en la vista de auditoría.

## Riesgos y límites

- Las escrituras hechas fuera de SIGIR no quedarán registradas; esa cobertura requeriría triggers adicionales o CDC, fuera del alcance aprobado.
- El modo estricto puede reducir disponibilidad si la tabla de auditoría no está disponible; esa es una decisión deliberada para no confirmar cambios sin rastro.
- La retención de IP queda pendiente de una política antes de producción.
- Un hash calculado sobre una fila no demuestra autoría, integridad previa ni validez jurídica; la interfaz debe describir únicamente el cálculo local realizado.
