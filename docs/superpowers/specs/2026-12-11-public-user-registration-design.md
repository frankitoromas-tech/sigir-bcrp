# SIGIR: registro público con aprobación administrativa

**Estado:** Implementado y verificado en entorno de ensayo
**Fecha:** 2026-12-11

## Contexto

SIGIR autentica cuentas desde `usuarios_app`. Solo ADMIN puede crear cuentas desde `Usuarios`; las solicitudes públicas no existen. La especificación de autenticación anterior excluye el registro público. Este documento reemplaza esa exclusión, sin cambiar las demás decisiones de autenticación y autorización.

El usuario decidió:

- Permitir solicitudes desde la pantalla de acceso para cualquier dirección de correo.
- No solicitar verificación por correo ni enviar notificaciones por email.
- Mantener cada solicitud bloqueada hasta que ADMIN la apruebe.
- Permitir que ADMIN elija el rol durante la aprobación.
- Gestionar solicitudes pendientes desde la página `Usuarios`.
- Mantener las solicitudes separadas de las cuentas operativas.

## Objetivos

- Dar a visitantes una forma visible de solicitar una cuenta desde el login.
- Mantener el alta sujeta a aprobación administrativa antes de habilitar el acceso.
- No permitir que el visitante elija o conceda su propio rol.
- Registrar solicitudes, aprobaciones y rechazos en la bitácora existente.
- Evitar que contraseñas en texto claro o hashes aparezcan en respuestas, eventos o registros de aplicación.
- Mantener la compatibilidad con las migraciones H2 y PostgreSQL.

## Fuera de alcance

- Activación automática de cuentas.
- Verificación de correo, recuperación por correo o notificaciones SMTP.
- Registro de cuentas privilegiadas sin decisión explícita de ADMIN.
- Migrar o modificar automáticamente una base persistente.
- Desplegar los cambios en contenedores o servicios externos.

## Arquitectura y flujo

1. En `login.html`, una acción secundaria `Solicitar cuenta` cambia a un formulario accesible sin abandonar la pantalla. El formulario pide nombre, correo, contraseña y confirmación. No muestra un selector de rol.
2. El cliente valida los campos y envía la solicitud mediante `ApiClient`, que obtiene y adjunta el token CSRF como en las demás mutaciones.
3. `POST /api/v1/auth/registration-requests` valida y normaliza los datos, codifica la contraseña con BCrypt y guarda una solicitud pendiente. El endpoint no crea una fila en `usuarios_app`, por lo que la solicitud no puede iniciar sesión.
4. El endpoint devuelve `202 Accepted` con el mismo mensaje genérico si el correo está disponible, ya existe una cuenta o ya tiene una solicitud pendiente. Así no revela si una dirección está registrada. Un rechazo por límite de solicitudes devuelve `429` sin guardar datos.
5. La interfaz informa que la solicitud quedó pendiente de aprobación. No inicia sesión ni afirma que la cuenta ya esté activa.
6. La página `Usuarios`, disponible solo para ADMIN, presenta la lista de pendientes. ADMIN puede aprobar una solicitud seleccionando uno de los roles existentes, o rechazarla.
7. La aprobación crea la cuenta activa y elimina la solicitud en una transacción. El usuario conserva la contraseña que eligió durante el registro y no queda obligado a cambiarla al primer acceso. El rechazo elimina la solicitud sin crear una cuenta. En ambos casos, la bitácora conserva el evento y la identidad del actor.
8. La aprobación y el rechazo bloquean la fila pendiente durante la transacción para impedir resoluciones simultáneas. Antes de aprobar, el backend vuelve a comprobar que no exista ya una cuenta con ese correo. Si otro ADMIN la creó mientras la solicitud estaba pendiente, la aprobación devuelve un conflicto sin perder la solicitud.

## Modelo de datos

Crear `solicitudes_usuarios` con estos campos:

| Campo | Uso |
| --- | --- |
| `id` | Identificador generado |
| `email` | Correo normalizado |
| `nombre` | Nombre indicado por la persona |
| `password_hash` | Hash BCrypt mientras la solicitud está pendiente |
| `solicitado_en` | Fecha y hora de creación |

El correo tendrá una restricción única dentro de la tabla de solicitudes. La comprobación de correo existente y la inserción se ejecutarán dentro de una transacción; la restricción única resolverá solicitudes simultáneas. Al aprobar o rechazar, se elimina la fila y con ella el hash pendiente. La tabla no conserva solicitudes resueltas; la bitácora conserva su resultado.

Al aprobar, crear `usuarios_app` con el correo y nombre de la solicitud, el hash BCrypt recibido, el rol elegido por ADMIN, `activo=true`, `debe_cambiar_password=false` y `creado_por` igual al administrador que aprobó.

## API y autorización

| Ruta | Acceso | Comportamiento |
| --- | --- | --- |
| `POST /api/v1/auth/registration-requests` | Público con CSRF | Guarda una solicitud pendiente y responde de forma genérica |
| `GET /api/v1/admin/users/registration-requests` | `ADMIN` | Lista solicitudes pendientes sin incluir hashes |
| `POST /api/v1/admin/users/registration-requests/{id}/approve` | `ADMIN` | Recibe el rol elegido, crea la cuenta y elimina la solicitud |
| `POST /api/v1/admin/users/registration-requests/{id}/reject` | `ADMIN` | Rechaza y elimina la solicitud |

El endpoint público solo recibe nombre, email y contraseña. El servidor asigna el estado pendiente y no acepta campos de rol, `activo`, identificador ni creador. Las rutas administrativas quedan protegidas tanto en Spring Security como en las comprobaciones existentes de la interfaz. CSRF se mantiene habilitado.

La contraseña nueva debe cumplir la longitud mínima de 12 caracteres ya exigida por el cambio de contraseña. El backend valida nombre y formato de correo. El cliente confirma que ambas contraseñas coincidan; el servidor nunca devuelve el hash ni la contraseña.

## Bitácora

Añadir eventos estructurados:

- `USER_REGISTRATION_REQUESTED`, con resultado exitoso o rechazado por duplicado.
- `USER_REGISTRATION_APPROVED`, atribuido al ADMIN y con el rol concedido.
- `USER_REGISTRATION_REJECTED`, atribuido al ADMIN.

El evento de solicitud conserva el correo intentado y la IP de origen conforme a la política existente para eventos de autenticación. `USER_REGISTRATION_REQUESTED` se añadirá a los tipos que pueden incluir IP. Los eventos de aprobación y rechazo no guardan contraseña ni hash. El guardado de la solicitud y su evento, así como la resolución y su evento, comparten transacción: si la bitácora falla, la operación de negocio también falla. Los rechazos del límite Nginx quedan fuera de la bitácora de base de datos porque no llegan al backend.

## Protección contra abuso

- Limitar `POST /api/v1/auth/registration-requests` en Nginx a 5 solicitudes por minuto por dirección IP, con una ráfaga de hasta 3, y configurar `limit_req_status 429` para que el proxy devuelva el estado documentado.
- Aplicar el límite en una ubicación exacta para la ruta de registro, antes del proxy genérico de `/api/`.
- En Docker Compose, publicar el puerto del backend únicamente en `127.0.0.1`; el frontend continuará accediendo al backend por la red interna. El endpoint no debe quedar públicamente accesible por una ruta que evite Nginx.
- No confiar en `X-Forwarded-For` para decidir la IP si no se configura explícitamente un proxy de confianza.
- Como no hay verificación de correo, ADMIN debe validar la identidad de la persona por el proceso institucional existente antes de aprobar. El formulario indicará que la solicitud no habilita el acceso hasta ser aprobada.

## Interfaz

### Login y solicitud

- Añadir una acción secundaria visible `Solicitar cuenta` bajo el formulario de acceso.
- Mostrar el formulario de registro en la misma tarjeta, con campos de nombre, correo, contraseña y confirmación.
- Ofrecer volver al login sin perder el contexto de la página.
- Mostrar validaciones por campo, errores de red y límite de solicitudes, y un mensaje de recepción que indique que ADMIN debe aprobar la cuenta. Como SIGIR no enviará correos, indicar que la persona debe consultar el resultado con ADMIN por el canal institucional existente.
- Mantener los controles por teclado y lector de pantalla. No añadir enlaces que apunten a destinos no existentes.

### Administración de solicitudes

- Añadir a `Usuarios` un panel de solicitudes pendientes con nombre, correo y fecha.
- Dar a ADMIN acciones visibles para aprobar o rechazar. Al aprobar, mostrar un selector con los roles ya soportados por SIGIR.
- Incluir estados de carga, vacío, error y confirmación. No exponer hashes ni contraseñas en el listado.
- Mantener el listado de cuentas activas y el flujo existente `Crear usuario`.

## Migraciones y despliegue

- Añadir una migración Flyway portable `V4__create_user_registration_requests.sql` bajo `db/migration`. La versión V3 ya corresponde a la migración PostgreSQL específica del trigger append-only; H2 carga las migraciones comunes y PostgreSQL carga ambas ubicaciones.
- Mantener sincronizados el esquema SQL de referencia y la documentación de base de datos.
- No usar `ddl-auto` como sustituto de la migración.
- Probar en bases temporales H2 y PostgreSQL Testcontainers. No ejecutar la migración contra el volumen persistente, no reconstruir servicios y no desplegar en esta tarea.

## Validación

- Pruebas de servicio para normalización, BCrypt, duplicados, límites, resolución concurrente y eliminación de solicitudes.
- Pruebas de API para CSRF, respuesta genérica de duplicados, validación, autorización ADMIN y ausencia de acceso para solicitudes pendientes.
- Pruebas de aprobación con cada rol permitido, rechazo, atomicidad con auditoría y ausencia de contraseñas o hashes en eventos y DTOs.
- Pruebas Flyway en H2 y PostgreSQL Testcontainers.
- Pruebas de navegador: abrir y cerrar el formulario, validaciones, respuesta pendiente, errores, controles de ADMIN y reflujo móvil.
- Verificar en Nginx el límite por IP y que el puerto del backend no sea accesible desde interfaces externas.

## Riesgos y límites

- Al no verificar correo, una persona puede enviar una dirección ajena. ADMIN debe comprobar la identidad fuera de SIGIR antes de conceder un rol.
- Al no enviar correos, SIGIR no notifica a la persona cuando ADMIN aprueba o rechaza. La persona deberá consultar el resultado con ADMIN por el canal institucional existente.
- Las direcciones de correo pueden quedar en la bitácora como identificadores de eventos; la política de retención existente sigue aplicando.
- El límite por IP puede afectar a varias personas detrás de una misma red institucional. El valor se debe ajustar si el despliegue real lo requiere.
- El límite Nginx no protege instalaciones que publiquen el backend fuera del proxy. El backend debe permanecer privado en despliegues públicos.
