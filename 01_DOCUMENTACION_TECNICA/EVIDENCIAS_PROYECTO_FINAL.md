# SIGIR-BCRP. Evidencias de implementación y pruebas

**Proyecto Final, Semana 18**

La consigna asigna 60 % al hito de testing, 70 % a seguridad, 80 % a despliegue, 90 % a monitoreo y 100 % a la entrega con mantenimiento. La matriz indica qué capacidad se comprobó y en qué versión se obtuvo el resultado.

## Versiones y ambientes

| Referencia | Alcance de la evidencia |
| --- | --- |
| `19c2c03`, ensayo Compose | Ejecución de cinco contenedores, datos semilla en PostgreSQL 15, rendimiento HTTP, comprobación de respaldo y mantenimiento. El registro se publicó el 4 de diciembre de 2026 a las 21:41, hora de Lima, 5 de diciembre a las 02:41 UTC. [Commit](https://github.com/frankitoromas-tech/sigir-bcrp/commit/19c2c03) · [Registro](https://github.com/frankitoromas-tech/sigir-bcrp/issues/2#issuecomment-7430465440) |
| `e8d3c21`, base de esta entrega | El 11 de diciembre de 2026 se repitieron las pruebas Maven y los ensayos de recuperación sobre el código de `main`. Se ensayó también el arranque en una red Docker interna con el healthcheck de Nginx corregido. [Commit](https://github.com/frankitoromas-tech/sigir-bcrp/commit/e8d3c21) |
| PR #12, `2208165` | Resultados ampliados de seguridad, cobertura y E2E sobre la rama de QA. El PR figura abierto a la fecha de corte. [PR #12](https://github.com/frankitoromas-tech/sigir-bcrp/pull/12) · [Ejecución CI](https://github.com/frankitoromas-tech/sigir-bcrp/actions/runs/48153534290) |

## Correspondencia con la rúbrica

| Hito de la consigna | Evidencia | Alcance y observaciones |
| --- | --- | --- |
| Testing, 60 % | 24 pruebas JUnit en 7 suites con resultado aprobado en la base de la entrega. El [reporte de QA del frontend](../04_FRONTEND_UI/QA_VERIFICATION_REPORT.md) registra una campaña histórica de 35/35 comprobaciones. | La ejecución Maven verifica clases de dominio, servicios, controladores, worker y salud. La campaña de frontend pertenece a su revisión anterior y conserva su ámbito. |
| Seguridad, 70 % | Configuración base de Spring Security, controles de acceso por rol y validación. El PR #12 añade pruebas del contexto Spring y reporte integrado. El CI registra verificaciones exitosas de JUnit/JaCoCo, análisis estático, dependencias y E2E. | Los resultados ampliados identifican la rama que los ejecutó. La cuenta de tests y la cobertura de ese PR quedan separadas del resultado Maven local de la base. [Reporte de seguridad del PR](https://github.com/frankitoromas-tech/sigir-bcrp/blob/2208165f19a3b0badae588ca36e7e87b4d5fe659/01_DOCUMENTACION_TECNICA/REPORTE_PRUEBAS_SEGURIDAD_INTEGRAL.md) |
| Despliegue, 80 % | Ensayo local con Maven, contenedores, Nginx y PostgreSQL. Cinco contenedores iniciados, endpoint de salud operativo mediante Nginx y objetivo Prometheus en estado disponible. | Se resolvió el problema de permiso sobre logs ajustando el volumen y el propietario. Se alineó la imagen Maven y se documentó el arranque reproducible. [Guía y observaciones](../05_DESPLIEGUE_Y_SCRIPTS/README.md) |
| Monitoreo, 90 % | Logback y MDC, Actuator, Micrometer/Prometheus, reglas configuradas y medición local de rendimiento. | 32 respuestas HTTP 200 en 32 solicitudes, concurrencia 4, p95 de 209,1 ms y 34,23 solicitudes/s en el ensayo de despliegue. La carga de reglas no acredita cada disparo ni disponibilidad sostenida de plataformas externas. [Plan y límites](PLAN_MONITOREO_Y_OBSERVABILIDAD.md) |
| Mantenimiento y producto, 100 % | Crontab, `pg_dump`, checksum, `VACUUM ANALYZE` histórico y ejercicio de restauración separado. | El ejercicio controla integridad y legibilidad del conjunto de datos semilla. RPO y RTO se tratan como objetivos operativos limitados a la demo. [Plan y procedimiento](PLAN_MANTENIMIENTO_Y_BACKUPS.md) |
| Sustentación | Presentación y guion de la entrega con reparto por integrante. | El guion distribuye los temas dentro del límite aproximado de 10 minutos. Una práctica cronometrada confirma la duración oral efectiva. [Guion](SIGIR_BCRP_Guion_Sustentacion_Semana_18.md) |

## Pruebas ejecutadas el 11 de diciembre

### Compilación y suite de la base

| Campo | Registro |
| --- | --- |
| Código | `e8d3c21` |
| Entorno | JDK 17, Maven, equipo local |
| Comando | `mvn -B -f 03_BACKEND_SPRINGBOOT/pom.xml clean package` |
| Salida | `BUILD SUCCESS`, 24 pruebas en 7 suites, 0 fallos, 0 errores y 0 omisiones |
| Duración total de Maven | 18,526 s |
| Artefacto | JAR de backend generado bajo `03_BACKEND_SPRINGBOOT/target/` |

Surefire permite comprobar la cuenta de tests a partir de los informes `TEST-*.xml` en `target/surefire-reports`. El resultado respalda el empaquetado y la suite de esta revisión. La cobertura se informa en el resultado separado de QA.

### Respaldo y recuperación

Se ejecutaron los scripts versionados en un PostgreSQL 15 desechable con red deshabilitada. La base de origen `sigir_prueba_origen` se inicializó con el esquema y los datos semilla del repositorio. `sigir_prueba_recuperada` se creó vacía como destino independiente.

| Control | Resultado |
| --- | --- |
| Generación del volcado | Archivo SQL comprimido de 5 505 bytes |
| Integridad | Archivo SHA-256 verificado y `gzip -t` exitoso |
| Restauración | Carga SQL completada en la base de destino |
| Paridad de datos | Seis tablas en ambas bases y conteos coincidentes de 5 entidades, 3 categorías y 3 incidentes |
| Integridad de esquema | Trigger de bitácora presente y habilitado en el destino |
| Tiempo observado | 0,378 s para restauración y verificación de la muestra semilla |
| Cierre | Se retiró el contenedor de ensayo. El repositorio conserva el resultado del ejercicio. |

La primera corrida comprobó la presencia de seis tablas, los conteos de entidades, categorías e incidentes y el estado del disparador. Dos corridas adicionales repitieron la restauración y compararon el conteo y un resumen de las filas ordenadas de cada tabla. Coincidieron las 3 categorías, los 5 contactos, las 5 entidades, los 8 cambios de estado y los 3 incidentes. La tabla de reportes estaba vacía en ambas bases.

La duración es una observación sobre un conjunto mínimo de datos. El tiempo de recuperación incluye preparación y controles adicionales en un escenario operativo completo. El ensayo de recuperación acredita esa ejecución concreta. La frecuencia automática y la retención se sustentan con configuración y se comprueban por fecha con los logs de operación.

## Arranque del entorno de demostración

El 11 de diciembre se reconstruyeron las imágenes y se inició Docker Compose con aislamiento de red, telemetría desactivada y bases de datos de ensayo. Los cinco servicios quedaron en ejecución y el healthcheck marcó saludables a PostgreSQL, la API y Nginx. Nginx devolvió HTTP 200 para la consola de ingreso y Actuator devolvió `UP` por el proxy. Prometheus alcanzó el objetivo del backend y cargó cuatro reglas. El contenedor de mantenimiento tenía tres tareas en su crontab.

En la primera corrida, el healthcheck del frontend usaba `localhost`. Dentro del contenedor, Wget resolvió la dirección IPv6 y recibió conexión rechazada. El check funciona con la dirección de escucha IPv4 `127.0.0.1`. [Guía de despliegue](../05_DESPLIEGUE_Y_SCRIPTS/README.md)

## Documentación de código

El [Javadoc HTML de la base de entrega](anexos/SIGIR_BCRP_Javadoc_Semana_18.zip) se generó sobre `e8d3c21`. El ZIP contiene 129 páginas HTML en 149 entradas. Extraer el archivo y abrir `apidocs/index.html`. El comando empleó el modo sin DocLint para generar la documentación con los comentarios existentes.

```bash
mvn -B -f 03_BACKEND_SPRINGBOOT/pom.xml javadoc:javadoc -Ddoclint=none -Dnotimestamp=true
```

En la rama de QA, el PR #12 registra otro Javadoc con DocLint estricto. [Anexo Javadoc de la rama QA](https://github.com/frankitoromas-tech/sigir-bcrp/blob/2208165f19a3b0badae588ca36e7e87b4d5fe659/01_DOCUMENTACION_TECNICA/ANEXO_JAVADOC_SIGIR_BCRP.md)

## Pruebas en la rama de QA

El [PR #12](https://github.com/frankitoromas-tech/sigir-bcrp/pull/12) declara 51 tests sin fallos, cobertura JaCoCo del 75,3 % de líneas y cuatro comprobaciones Actuator aprobadas en una ejecución local de su rama con H2. La [corrida de CI](https://github.com/frankitoromas-tech/sigir-bcrp/actions/runs/48153534290) informa resultados exitosos de JUnit/JaCoCo y E2E de Actuator. Estas comprobaciones amplían los casos de control de acceso, formato de errores y observabilidad en la rama del PR.

## Observaciones y alcance

| Observación | Ajuste o estado | Evidencia |
| --- | --- | --- |
| La documentación del avance listaba 8 pruebas y un alcance de Semana 12. | La entrega de Semana 18 documenta ejecución de base, ensayo de recuperación y la rama QA por separado. | Informes Surefire de esta ejecución, [PR #12](https://github.com/frankitoromas-tech/sigir-bcrp/pull/12). |
| La política de disposición de logs y la programación requieren verificar zona horaria y retención efectiva. | Se documentaron alcance de la poda semanal y procedimiento para comprobar hora del contenedor. | [Plan de mantenimiento](PLAN_MANTENIMIENTO_Y_BACKUPS.md). |
| La alerta del proxy de disponibilidad y la métrica exportada usan nombres distintos en la base. | El plan identifica el desajuste y delimita el resultado del taller a la carga de las reglas y al scrape. | [Plan de monitoreo](PLAN_MONITOREO_Y_OBSERVABILIDAD.md). |
| La disponibilidad en Actuator es estimada con registros del escenario de demo. | El umbral interno del 99,90 % se aplica al indicador estimado a partir de incidentes abiertos. | [Cálculo en el código base](../03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/monitoring/CceSwitchHealthIndicator.java). |

Las observaciones corresponden a la ejecución en el laboratorio y a la revisión del código del equipo.
