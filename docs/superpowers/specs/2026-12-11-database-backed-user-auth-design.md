# SIGIR-BCRP: autenticación y gestión de usuarios con PostgreSQL

**Estado:** Diseño propuesto, pendiente de revisión final del usuario
**Fecha:** 2026-12-11

## Contexto

El portal actual valida tres cuentas de demostración en `04_FRONTEND_UI/js/auth-rbac.js`, guarda la sesión y el rol en `sessionStorage`, y genera un OTP aleatorio en el navegador. El backend usa Spring Security sin estado, HTTP Basic, usuarios locales en memoria y un proveedor LDAP. No existe una tabla operativa de usuarios en el esquema PostgreSQL, aunque documentación previa menciona `usuarios_ad`.

El entorno local activo utiliza PostgreSQL con un volumen persistente. El cambio debe ser incremental y preservar todas las tablas y datos existentes.

## Objetivos

- Autenticar las cuentas de SIGIR contra PostgreSQL desde Spring Security.
- Permitir que solo un usuario `ADMIN` autenticado cree cuentas y consulte el listado.
- Soportar los roles `ADMIN`, `SUPERVISOR`, `OPERADOR` y `AUDITOR`.
- Guardar únicamente hashes BCrypt y no exponer credenciales en el frontend, logs o respuestas ordinarias.
- Proporcionar una contraseña temporal generada durante el alta y exigir su cambio al primer acceso.
- Reemplazar los accesos demo y el OTP aleatorio, que no constituye MFA.
- Actualizar la instancia Docker local después de las pruebas, con backup previo y sin reinicializar ni eliminar el volumen de PostgreSQL.

## Fuera de alcance

- Registro público, invitaciones por correo, recuperación por correo y configuración SMTP.
- Integración con un Directorio Activo real o MFA real.
- Acceso de escritura a PostgreSQL desde Adminer.
- Despliegue público o afirmaciones de cumplimiento para un sistema real del BCRP.

## Arquitectura

1. El frontend servido por Nginx llama a endpoints del backend en el mismo origen.
2. Spring Security mantiene sesiones de servidor. La cookie de sesión será `HttpOnly`, con `SameSite=Strict`; el atributo `Secure` se habilita con HTTPS y puede deshabilitarse únicamente en el entorno local HTTP.
3. CSRF permanece habilitado para las operaciones que modifican estado. El frontend obtiene y reenvía el token CSRF mediante el flujo definido por Spring Security.
4. Se retiran las contraseñas y roles de demostración del JavaScript, la autenticación basada en `sessionStorage` como fuente de autoridad, HTTP Basic y el OTP aleatorio.
5. Se limita CORS al origen de la aplicación o se elimina si el proxy garantiza mismo origen.
6. El rol efectivo siempre procede de la sesión autenticada del backend; el cliente no puede otorgarse privilegios modificando almacenamiento local.

## Modelo de cuenta

Crear una tabla `usuarios_app` con:

- ID generado, correo normalizado único, nombre visible.
- Hash de contraseña BCrypt.
- Rol restringido a `ADMIN`, `SUPERVISOR`, `OPERADOR` o `AUDITOR`.
- Indicadores `activo` y `debe_cambiar_password`.
- Fechas de creación y referencia opcional al administrador creador.

Las contraseñas temporales se generan con un generador criptográficamente seguro, se muestran una sola vez al administrador que creó la cuenta y nunca se guardan ni registran en texto plano. La contraseña elegida por el usuario al cambiarla debe satisfacer una longitud mínima de 12 caracteres. La cuenta temporal queda obligada a cambiar su contraseña antes de usar las demás funciones.

## Bootstrap del primer administrador

- Provisionar el primer administrador usando `SIGIR_BOOTSTRAP_ADMIN_EMAIL` y `SIGIR_BOOTSTRAP_ADMIN_PASSWORD` desde la configuración local ignorada por Git.
- No incluir contraseña por defecto en el repositorio ni en imágenes.
- Si no hay usuarios y faltan las variables requeridas, fallar con un mensaje de configuración explícito en vez de iniciar sin una vía administrativa.
- Crear el usuario de bootstrap idempotentemente; reiniciar el backend no restablece su contraseña ni crea duplicados.

## API y permisos

Rutas propuestas:

| Ruta | Acceso | Comportamiento |
| --- | --- | --- |
| `GET /api/v1/auth/csrf` | Público | Entrega el token CSRF inicial |
| `POST /api/v1/auth/login` | Público | Verifica credenciales y crea sesión |
| `GET /api/v1/auth/me` | Autenticado | Devuelve identidad, rol y si debe cambiar contraseña |
| `POST /api/v1/auth/logout` | Autenticado | Invalida sesión |
| `POST /api/v1/auth/password` | Autenticado | Cambia contraseña; permitido durante el cambio obligatorio |
| `GET /api/v1/admin/users` | `ADMIN` | Lista cuentas sin hashes ni secretos |
| `POST /api/v1/admin/users` | `ADMIN` | Crea una cuenta y devuelve la contraseña temporal solo en esta respuesta |

La matriz de autorización será explícita tanto en Spring Security como en la interfaz:

| Rol | Permisos |
| --- | --- |
| `ADMIN` | Todas las capacidades operativas y de consulta; crear/listar cuentas |
| `SUPERVISOR` | Operaciones completas sobre incidentes, entidades y reportes; sin administración de cuentas |
| `OPERADOR` | Consultar y crear/mitigar incidentes, consultar/generar reportes; no cerrar incidentes ni administrar cuentas |
| `AUDITOR` | Consultar entidades, incidentes e historial; generar/exportar reportes; sin mutaciones operativas ni administración de cuentas |

La autorización se aplica en el backend además de ocultar controles en la interfaz. Mientras `debe_cambiar_password` sea verdadero, solo se permitirán perfil, cambio de contraseña, CSRF y cierre de sesión.

## Interfaz

- Adaptar `login.html` y su JavaScript para login/logout de backend, con correo y contraseña como único paso, errores claros, estado de envío y manejo de sesión/cambio obligatorio.
- Añadir una vista de usuarios para `ADMIN` con encabezado y acción principal visibles, listado legible, y formulario de creación: correo, nombre y rol.
- Mostrar la contraseña temporal una sola vez tras crear una cuenta, con aviso para copiarla y entregarla por canal seguro.
- Hacer visibles los roles/estados y proporcionar estados de carga, lista vacía y error; la lista debe reacomodarse a tarjetas en pantallas estrechas y seguir siendo operable con teclado/lector de pantalla.
- Al entrar con `debe_cambiar_password`, llevar a una pantalla enfocada en el cambio, explicar por qué se requiere y no mostrar navegación operativa hasta completar el cambio.
- Mantener la identidad visual existente. La mejora UX se limita a login, cambio obligatorio y administración de cuentas; no reorganiza las otras vistas del NOC.
- Mantener fuera los botones de perfiles de demostración. El [diseño de solicitudes de cuenta](2026-12-11-public-user-registration-design.md) amplía el comportamiento del portal.
- Eliminar la presentación del token aleatorio como segundo factor.

## Migración y despliegue local

- Añadir una migración versionada e incremental para `usuarios_app`, con índices y restricciones; no modificar ni truncar las tablas de negocio existentes.
- Aplicar la migración a la base persistente únicamente después de crear y comprobar un `pg_dump`.
- Reconstruir los contenedores frontend y backend y comprobar que el healthcheck, login y API siguen operativos. No recrear el volumen ni reinicializar PostgreSQL.
- Las tres cuentas demo actuales no se migran porque sus credenciales conocidas están publicadas en el frontend; el administrador de bootstrap crea las cuentas nuevas.
- Si las pruebas o el healthcheck fallan, detener la actualización y dejar intactos los datos existentes. La migración aditiva no elimina tablas al revertir el código.

## Validación

- Pruebas unitarias de creación/validación de usuarios, normalización de correo y codificación BCrypt.
- Pruebas de API para login correcto/incorrecto, logout, cambio obligatorio y cuenta inactiva.
- Pruebas de autorización: solo `ADMIN` lista y crea cuentas; los demás roles reciben 403.
- Pruebas de persistencia, correo duplicado, contraseña temporal de un solo momento y ausencia de hashes en respuestas.
- Pruebas de CSRF/sesión y smoke test de navegador del flujo login → cambio de contraseña → alta de cuenta.
- Ejecutar la suite Maven existente y las pruebas específicas; solo actualizar la instancia local si pasan.

## Riesgos y decisiones

- Las cuentas locales sustituyen el flujo de demostración/LDAP para este prototipo; no deben presentarse como identidad institucional real.
- La contraseña temporal visible una vez requiere que el administrador la entregue de forma segura.
- Una cookie de sesión requiere HTTPS fuera del entorno local.
- El control de roles del frontend no es un límite de seguridad; todas las rutas quedan protegidas por Spring Security.
