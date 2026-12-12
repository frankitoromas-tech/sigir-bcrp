# SIGIR-BCRP. Plan de mantenimiento y respaldos

**Proyecto Final, Semana 18**

El servicio `sigir-maintenance-cron` comprueba la salud, respalda PostgreSQL y ejecuta el mantenimiento semanal. Para comprobar la recuperación, el equipo restaura una copia de la base de demostración en una instancia desechable de PostgreSQL 15.

## Tareas y responsables

| Tarea | Frecuencia configurada | Responsabilidad | Registro esperado |
| --- | --- | --- | --- |
| Sondeo de API y base de datos | Cada 5 minutos | Operación de la demo | HTTP de Actuator, respuesta de `pg_isready` y advertencias en `cron_health.log` |
| Respaldo completo de PostgreSQL | Diario, 02:00 | Responsable de datos | Volcado SQL comprimido, archivo SHA-256 acompañante, hora y resultado |
| Poda de logs comprimidos y `VACUUM ANALYZE` | Domingos, 03:00 | Responsable de datos y despliegue | Resultado de la limpieza, uso de disco y estado de `VACUUM ANALYZE` |
| Prueba de restauración | Antes de la demostración y tras cambios de esquema o imagen | Responsable de datos, con verificación de QA | Base de destino aislada, versión, archivos, duración y controles de aceptación |

Los horarios se interpretan en el reloj del contenedor `sigir-maintenance-cron`. El comentario del crontab menciona la hora peruana, pero el entorno Compose base no fija una zona horaria. Registrar el desfase observado con `docker compose exec -T sigir-maintenance-cron date '+%F %T %Z %z'` y confirmar el horario antes de dar por programada una ventana en Perú. [Crontab](../05_DESPLIEGUE_Y_SCRIPTS/cron/sigir-maintenance.cron) · [Compose](../05_DESPLIEGUE_Y_SCRIPTS/docker-compose.yml)

## Respaldo, retención y verificación

1. Al terminar una preparación de demo, comprobar espacio libre y disponibilidad de PostgreSQL. Confirmar que estén en uso el usuario y la base del entorno de práctica.
2. Ejecutar `backup_postgres.sh` en el servicio de mantenimiento o verificar que corrió la tarea programada. El script usa `pg_dump`, comprime con `gzip` y guarda el par `sigir_bcrp_YYYYMMDD_HHMMSS.sql.gz` y `.sql.gz.sha256` en `05_DESPLIEGUE_Y_SCRIPTS/backups` del host. `DRY_RUN=1` genera un archivo de simulación para comprobar el flujo, destinado exclusivamente a esa prueba.
3. Verificar el archivo comprimido con `gzip -t` y el manifiesto con `sha256sum -c` desde el directorio de respaldo. Conservar juntos ambos archivos. El hash comprueba la integridad respecto del manifiesto. La recuperación de tablas, funciones y datos requiere una prueba de restauración.
4. Conservar la retención configurada de 14 días salvo una decisión de operación documentada. Copiar fuera del volumen de la aplicación los pares que deban sobrevivir a una falla del equipo. Los archivos permanecen en almacenamiento controlado y fuera del repositorio.

El script fija `BACKUP_RETENTION_DAYS=14` por defecto y aplica la eliminación con `find -mtime +N`. La condición de tamaño y el checksum pueden resultar válidos aunque el comando de volcado falle en la tubería. Tratar el resultado como candidato a respaldo hasta validar el contenido SQL mediante una recuperación. [Script de respaldo](../05_DESPLIEGUE_Y_SCRIPTS/scripts/backup_postgres.sh)

## Procedimiento de recuperación aislada

1. Elegir un par validado del mismo entorno académico. Registrar SHA-256, fecha con zona horaria, versión de PostgreSQL y hora de inicio del ejercicio.
2. Preparar PostgreSQL 15 con red, volumen, puerto y base independientes del servicio operativo. Crear una base de destino vacía y desechable. El volcado puede contener instrucciones de eliminación para recrear el esquema. Configurar los parámetros `POSTGRES_HOST`, `POSTGRES_PORT`, `POSTGRES_DB` y `POSTGRES_USER` hacia el destino temporal y comprobarlos antes de ejecutar. Suministrar las credenciales solo mediante el mecanismo local de autenticación.
3. Ejecutar `restore_postgres.sh` con la ruta del volcado en la instancia aislada. Confirmar el destino en la pregunta del script y conservar las salidas de la comprobación SHA-256 y de `psql` con detención por error.
4. Verificar que estén las tablas del catálogo, incidentes, historial de estados y reportes, los conteos que correspondan al volcado y los triggers esperados. Una instancia de prueba de la API conectada a ese destino permite comprobar salud y lectura del catálogo.
5. Registrar hora de fin y duración. Si falla, conservar el diagnóstico y probar un par anterior en una nueva instancia desechable. Tras completar el ejercicio, retirar la instancia temporal de manera controlada y conservar el registro de validación separado del SQL.

El script contempla recurrir a un contenedor de nombre fijo si falla la conexión directa. Para el ejercicio se utiliza un entorno aislado donde solo exista el PostgreSQL de recuperación y donde `pg_isready` confirme el destino antes de empezar. [Script de recuperación](../05_DESPLIEGUE_Y_SCRIPTS/scripts/restore_postgres.sh)

## Objetivos de recuperación y mantenimiento preventivo

| Objetivo interno | Criterio de aceptación |
| --- | --- |
| RPO de hasta 24 horas en condiciones de respaldo diario exitoso | Existe un respaldo reciente, verificado y recuperable. Ante un trabajo omitido o fallido, calcular la antigüedad del último respaldo utilizable. |
| RTO objetivo de hasta 30 minutos para los datos semilla | Medir desde el inicio del ejercicio hasta que la base restaurada pasa sus controles de lectura. El compromiso se limita al tamaño de datos de la demo. |
| Uso de disco vigilado | Registrar el valor con el script de mantenimiento. El 85 % es referencia operativa para revisar almacenamiento y crecimiento. |
| Retención de logs | Coordinar límites de Logback con la poda semanal. Logback conserva hasta 30 días de logs generales y hasta 60 de errores; la poda de archivos `.gz` con más de 30 días puede eliminar también archivos comprimidos de errores en el volumen compartido. |

`maintenance_cleanup.sh health` genera resultados observables en logs. Valorar las advertencias junto con Actuator y los checks de Compose, pues el script registra advertencias y puede terminar con código de salida cero. `VACUUM ANALYZE` actualiza estadísticas y reduce el desperdicio habitual de espacio dentro de las tablas para su reutilización. [Script de mantenimiento](../05_DESPLIEGUE_Y_SCRIPTS/scripts/maintenance_cleanup.sh) · [Plan de monitoreo](PLAN_MONITOREO_Y_OBSERVABILIDAD.md)

## Evidencia disponible

El taller de despliegue registró un respaldo verificable y `VACUUM ANALYZE`. El 11 de diciembre se repitió el respaldo y se probó la restauración en PostgreSQL 15 aislado. Se comprobó el checksum, la paridad de conteos de seis tablas y el trigger de bitácora habilitado en destino. La configuración del cron acredita frecuencias previstas. El resultado de cada ejecución se comprueba en sus logs. [Registro del taller](https://github.com/frankitoromas-tech/sigir-bcrp/issues/2#issuecomment-7430465440) · [Anexo de evidencias](EVIDENCIAS_PROYECTO_FINAL.md)
