# SIGIR-BCRP. Guía de despliegue local

**Proyecto Final, Semana 18**

El entorno Docker Compose puede cargar datos semilla para la exposición del Curso Integrador I. El taller se ejecutó con Java 17, Spring Boot 3.3.3, Nginx, PostgreSQL 15 y Prometheus 2.53.0. Los registros de la ejecución y sus observaciones se conservan en el [anexo de evidencias](../01_DOCUMENTACION_TECNICA/EVIDENCIAS_PROYECTO_FINAL.md).

## Arquitectura del entorno

| Servicio de Compose | Contenedor | Función | Puerto de host predeterminado |
| --- | --- | --- | --- |
| `postgres-bcrp` | `sigir-postgres` | PostgreSQL 15, esquema y datos semilla montados desde `02_BASE_DE_DATOS` | 5432, ligado a loopback |
| `sigir-backend` | `sigir-api` | API Java 17 y endpoints Actuator | 8080, ligado a loopback |
| `sigir-frontend` | `sigir-ui` | Consola web y proxy inverso de Nginx para `/api/` y `/actuator/` | 8081 |
| `sigir-prometheus` | `sigir-prometheus` | Recolección de métricas y evaluación de reglas | 9090 |
| `sigir-maintenance-cron` | `sigir-maintenance-cron` | Sondeo de salud, respaldo y mantenimiento de PostgreSQL | Sin puerto publicado |

`pgdata_incident` conserva los datos. `sigir_backend_logs` comparte los registros de la API con mantenimiento. `prometheus_data` conserva las series de Prometheus. El esquema y los datos semilla se cargan durante la inicialización de un volumen PostgreSQL nuevo. [Configuración de Compose](docker-compose.yml)

## Autenticación local: primer administrador y cuentas

El prototipo guarda sus propias cuentas y sesiones. En la pantalla de acceso, **Solicitar cuenta** crea una solicitud pendiente. La persona consulta su resultado por el canal acordado con el administrador.

Antes del primer arranque, copia `.env.example` a `.env` y define `POSTGRES_PASSWORD` con una contraseña local no reutilizada. Si la tabla de cuentas está vacía, configura también `SIGIR_BOOTSTRAP_ADMIN_EMAIL` y `SIGIR_BOOTSTRAP_ADMIN_PASSWORD` con los datos elegidos para el primer `ADMIN`. Son valores locales, no los incluyas en Git, imágenes, logs ni capturas. No hay credenciales de administrador predeterminadas en Compose. Si la tabla está vacía y falta cualquiera de las variables de bootstrap, el backend debe detener su inicio con un error de configuración.

Compose entrega las dos variables de bootstrap al backend como valores opcionales vacíos. Tras crear el primer administrador, pueden dejarse en blanco en `.env`: un reinicio con cuentas existentes no vuelve a crear ni restablece al administrador. Compose toma los cambios de `.env` al crear o recrear el contenedor; `docker compose restart` conserva el entorno con el que ya fue creado. Mantener las variables no sirve para cambiar una contraseña existente. Con **Crear usuario**, ADMIN puede entregar una contraseña temporal por un canal seguro. La interfaz la muestra una sola vez. El usuario debe cambiarla en su primer acceso por una contraseña de al menos 12 caracteres. No se guarda ni registra la contraseña temporal en texto plano.

Para atender una solicitud, entra en **Usuarios → Solicitudes pendientes**. Comprueba la identidad por el canal acordado y selecciona el rol al aprobar. La persona conserva la contraseña que escogió. El sistema registra la decisión en la bitácora. La respuesta pública es la misma para solicitudes válidas y correos duplicados. Nginx limita la ruta a 5 solicitudes por minuto por IP, con ráfaga de 3. El backend queda en loopback y detrás del proxy. Desde el backend, la IP registrada es la del par inmediato; detrás de Nginx puede corresponder al propio proxy.

| Rol | Permisos previstos |
| --- | --- |
| `ADMIN` | Capacidades operativas y de consulta; listar y crear cuentas. |
| `SUPERVISOR` | Operaciones completas sobre incidentes, entidades e informes; sin administración de cuentas. |
| `OPERADOR` | Consultar y crear/mitigar incidentes, consultar/generar informes; no cerrar incidentes ni administrar cuentas. |
| `AUDITOR` | Consultar entidades, incidentes e historial; generar/exportar informes; sin mutaciones operativas ni administración de cuentas. |

El frontend y la API se comunican en el mismo origen a través de Nginx. Para un ensayo HTTP en loopback define `SIGIR_SESSION_COOKIE_SECURE=false` en el entorno de demo. En HTTPS conserva `true`. La autenticación usa sesión de servidor con cookie `HttpOnly` y `SameSite=Strict`; `Secure` debe habilitarse al usar HTTPS. Las operaciones que cambian estado requieren protección CSRF. El rol autorizado lo determina el backend, no el almacenamiento del navegador. La sesión se invalida al cerrar sesión.

## Construcción y arranque

El equipo de exposición necesita Docker Engine con Compose v2. Para ejecutar la suite Maven fuera de los contenedores, utilizar JDK 17 y Maven. Trabajar en un equipo aislado o en una VM conectada a una red privada de laboratorio. El backend y PostgreSQL se publican en loopback. La consola y Prometheus se publican según el archivo de Compose. Seleccionar un entorno protegido de conexiones externas y definir credenciales locales en `.env`. El archivo `.env`, los logs y los respaldos generados se excluyen de Git.

Ejecutar desde la raíz del repositorio.

```bash
mvn -B -f 03_BACKEND_SPRINGBOOT/pom.xml clean verify
cd 05_DESPLIEGUE_Y_SCRIPTS
test -f .env || cp .env.example .env
```

Completa `POSTGRES_PASSWORD` antes de arrancar; Compose rechazará el archivo si sigue vacío. Para una base recién creada, añade también los dos valores de bootstrap indicados arriba. En una instalación ya inicializada puedes mantenerlos vacíos. Configurar `SIGIR_TELEMETRIA_HABILITADA=false` durante una demostración sin conexiones a los endpoints del catálogo. Usa una cuenta de ensayo y prepara un ticket con datos sintéticos para la demostración.

```bash
docker compose config --quiet
docker compose up -d --build --wait
docker compose ps
```

### Migración de cuentas en una base existente

Flyway añade `usuarios_app`, `audit_events` y `solicitudes_usuarios` mediante migraciones versionadas y aditivas; no reemplaza ni trunca las tablas de negocio. Antes del primer arranque del backend con esta versión —que aplica la migración— genera y verifica un respaldo de PostgreSQL siguiendo el [procedimiento de mantenimiento](../01_DOCUMENTACION_TECNICA/PLAN_MANTENIMIENTO_Y_BACKUPS.md): conserva juntos el dump y su checksum, y valida el archivo antes de continuar. No vuelvas a ejecutar el DDL/seed de inicialización sobre una base existente, no elimines el volumen y no uses `docker compose down -v`. Si la migración o la comprobación de salud falla, detén la actualización y conserva la base y el respaldo.

El [Dockerfile de backend](Dockerfile_Backend) resuelve dependencias con Maven 3.9.9, empaqueta el JAR y lo ejecuta con JRE 17 bajo un usuario sin privilegios. La etapa de empaquetado de Docker omite los tests, por lo que la corrida `mvn clean verify` es la evidencia del nivel de pruebas. El backend espera el healthcheck de PostgreSQL. Nginx y Prometheus esperan el del backend.

## Comprobación y cierre

Ejecutar con los puertos predeterminados desde `05_DESPLIEGUE_Y_SCRIPTS`.

```bash
curl -fsS -o /dev/null -w 'Consola HTTP %{http_code}\n' http://127.0.0.1:8081/login.html
curl -fsS http://127.0.0.1:8081/actuator/health
curl -fsS http://127.0.0.1:9090/-/ready
docker compose exec -T postgres-bcrp sh -c 'pg_isready -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
docker compose exec -T sigir-maintenance-cron crontab -l
```

Para sustentar la demo, verificar la consola y comprobar el modo conectado con un perfil de demostración autorizado. Revisar el objetivo de Prometheus `sigir-bcrp-backend` y la hora del último scrape. Registrar commit, fecha y zona horaria, perfil, estado de los servicios y las incidencias observadas. Si falla un paso, consultar `docker compose logs --tail 50 sigir-backend` y verificar que PostgreSQL esté saludable, que coincidan las variables de entorno y que los puertos estén libres.

```bash
docker compose down
```

El cierre conserva los volúmenes de datos y el directorio local de respaldos. Consultar el [plan de mantenimiento y recuperación](../01_DOCUMENTACION_TECNICA/PLAN_MANTENIMIENTO_Y_BACKUPS.md) antes de sustituir una base o reinicializar sus volúmenes.

## Evidencia del taller de despliegue

El ensayo de diciembre acreditó cinco contenedores iniciados, PostgreSQL con cinco registros del catálogo de demostración, `/actuator/health` accesible por Nginx y el objetivo de Prometheus operativo. Se verificaron un `pg_dump`, su suma de comprobación y `VACUUM ANALYZE` en ese entorno. [Registro del ensayo](https://github.com/frankitoromas-tech/sigir-bcrp/issues/2#issuecomment-7430465440)

| Observación | Ajuste documentado | Evidencia |
| --- | --- | --- |
| La imagen Maven requerida dificultaba reproducir la construcción en el entorno del taller. | Alinear la imagen base a Maven 3.9.9 con Temurin 17 en Alpine. | [Dockerfile](Dockerfile_Backend) |
| El usuario sin privilegios del backend necesitaba escribir en el directorio de logs. | Crear el directorio con el propietario de ejecución y usar un volumen compartido de logs. | [Dockerfile](Dockerfile_Backend) y [Compose](docker-compose.yml) |
| La exposición necesitaba una sola entrada para consola, API y salud. | Configurar Nginx para servir el frontend y reenviar las rutas al backend. | [Configuración Nginx](nginx.conf) |

El 11 de diciembre se repitió el arranque en una red interna de Docker. El ensayo verificó el HTTP 200 de Nginx, salud `UP` de Actuator, recolección activa de Prometheus y carga de las tres tareas del crontab. En este ensayo se ajustó el healthcheck de la consola de `localhost` a `127.0.0.1` para consultar la dirección IPv4 de Nginx dentro del contenedor. [Evidencias del arranque](../01_DOCUMENTACION_TECNICA/EVIDENCIAS_PROYECTO_FINAL.md#arranque-del-entorno-de-demostración)

Los planes de la entrega detallan [monitoreo](../01_DOCUMENTACION_TECNICA/PLAN_MONITOREO_Y_OBSERVABILIDAD.md) y [mantenimiento](../01_DOCUMENTACION_TECNICA/PLAN_MANTENIMIENTO_Y_BACKUPS.md).
