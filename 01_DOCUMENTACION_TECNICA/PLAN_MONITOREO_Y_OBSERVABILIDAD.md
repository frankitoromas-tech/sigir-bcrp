# SIGIR-BCRP. Plan de monitoreo y observabilidad

**Proyecto Final, Semana 18**

Logback registra solicitudes y eventos de la API. Actuator comprueba el estado de los servicios de la demo y Prometheus recoge las métricas para analizar latencia e incidentes. El contexto normativo se estudia con el reglamento de interoperabilidad y el de niveles de calidad, incluida su modificación de 2025. Los umbrales, datos y escenarios de este plan pertenecen al prototipo académico. [Circular 0024-2022-BCRP](https://www.bcrp.gob.pe/docs/Transparencia/Normas-Legales/Circulares/2022/circular-0024-2022-bcrp.pdf) · [Circular 0009-2024-BCRP](https://www.bcrp.gob.pe/docs/Transparencia/Normas-Legales/Circulares/2024/circular-0009-2024-bcrp.pdf) · [Circular 0005-2025-BCRP](https://www.bcrp.gob.pe/docs/Transparencia/Normas-Legales/Circulares/2025/circular-0005-2025-bcrp.pdf)

## Componentes y flujo de datos

```mermaid
flowchart LR
    Web["Consola de demostración"] --> Proxy["Nginx"]
    Proxy --> API["API Spring Boot y Actuator"]
    API --> DB[("PostgreSQL")]
    API --> Logs["Logback y contexto MDC"]
    Logs --> Vol[("Volumen de logs")]
    Prom["Prometheus"] -->|"Scrape cada 10 s"| API
    Prom --> Rules["Evaluación de reglas cada 15 s"]
    Cron["Tarea de salud cada 5 min"] --> API
    Cron --> DB
```

| Componente | Comprobación |
| --- | --- |
| Nginx y `CorrelationIdFilter` | La respuesta incluye `X-Correlation-Id`. El filtro reutiliza el identificador de entrada si se suministra o genera uno; luego lo registra en el contexto MDC junto con el usuario cuando se encuentra autenticado en el interceptor. |
| Spring Boot Actuator | `/actuator/health` informa el estado agregado y sus componentes. `db` comprueba la conexión a la base. |
| `CceSwitchHealthIndicator` | Cuenta entidades activas e incidentes no cerrados consultando repositorios. `cceSwitch=UP` indica que pudo leer esos datos. El campo `estadoOperativo` informa si hay incidentes críticos en el escenario local. |
| Micrometer y Prometheus | Exportan contadores, temporizadores, gauges y métricas HTTP/JVM. El objetivo `sigir-bcrp-backend` se consulta cada 10 segundos y Prometheus evalúa las reglas cada 15 segundos. |
| Tarea programada | `maintenance_cleanup.sh health` consulta Actuator y `pg_isready` cada 5 minutos y deja resultados en los registros de mantenimiento. |

[Componentes Java de observabilidad](../03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/monitoring/) · [Configuración de Actuator](../03_BACKEND_SPRINGBOOT/src/main/resources/application.yml) · [Configuración de Prometheus](../05_DESPLIEGUE_Y_SCRIPTS/monitoring/prometheus.yml) · [Crontab](../05_DESPLIEGUE_Y_SCRIPTS/cron/sigir-maintenance.cron)

## Política de logs

El appender general escribe `sigir-bcrp-backend.log` en formato estructurado por línea con los campos `timestamp`, `level`, `service`, `traceId`, `usuario`, `thread`, `logger` y `message`. El archivo de errores `sigir-bcrp-backend-errors.log` utiliza el patrón legible de consola. El volumen compartido `sigir_backend_logs` conserva el historial entre reinicios. [Configuración de Logback](../03_BACKEND_SPRINGBOOT/src/main/resources/logback-spring.xml)

| Nivel | Uso durante la operación |
| --- | --- |
| `ERROR` | Investigar excepciones no controladas, persistencia indisponible u otro fallo que impide continuar. Correlacionar por `traceId` antes de reiniciar. |
| `WARN` | Revisar degradaciones recuperables y timeouts. Spring Web y el logger SQL tienen este umbral configurado. |
| `INFO` | Registrar arranque, solicitudes HTTP y eventos de negocio del prototipo. La consulta de Prometheus se omite en el log del filtro para reducir ruido. |
| `DEBUG` | Diagnosticar el ciclo de sondeo en el paquete del worker de telemetría. |

Logback rota cada día o por archivo de 10 MB. Define 30 días y 500 MB como límites del archivo general, y hasta 60 días para errores. La poda semanal elimina todos los archivos `.gz` con más de 30 días en su directorio de logs y también puede afectar los errores comprimidos. Para compartir evidencia, extraer solo el fragmento necesario y retirar identificadores y datos sensibles. [Poda y plazo operativo](PLAN_MANTENIMIENTO_Y_BACKUPS.md)

## Qué mide cada indicador

| Indicador | Serie o consulta | Alcance |
| --- | --- | --- |
| Incidentes creados | `sigir_incidentes_creados_total`, etiqueta `origen` | Distingue los registros manuales y automáticos. |
| Incidentes abiertos | `sigir_incidentes_activos` | Se actualiza al ejecutar el health indicator, que cuenta incidentes no cerrados. |
| Disponibilidad estimada | `sigir_sla_disponibilidad_percent` en la evidencia de scrape y `slaEstimadoPorcentaje` en Actuator | Estimación del escenario. Resta 0,24 puntos por incidente crítico y 0,08 por otro incidente abierto, con piso de 95 %. El 99,90 % es un umbral interno de este proxy. |
| Duración de sondeos | `sigir_telemetria_sondeo_duracion_seconds`, percentiles 0,50, 0,95 y 0,99 | Tiempo de respuesta del destino de prueba, con los endpoints del catálogo configurado. El worker tiene un retraso de 30 s entre ciclos de sondeo. |
| Informes compilados | `sigir_reportes_sft_compilados_total` | Conteo de exportaciones académicas generadas. El digest SHA-256 se usa para integridad del contenido. |
| Rendimiento HTTP | Histograma `http_server_requests_seconds_bucket` y pruebas de rendimiento del repositorio | El benchmark evalúa p95, errores y solicitudes por segundo. Su objetivo de comparación es p95 menor de 250 ms para la carga local definida. |
| Estado de la recolección | `up{job="sigir-bcrp-backend"}` | Valor 1 indica un scrape exitoso. |

Para verificar la disponibilidad temporal de un servicio se necesita una ventana medida y una definición de indisponibilidad. La disponibilidad estimada de Actuator solo permite comparar estados de los datos del prototipo. `UP` en `cceSwitch` acredita el acceso a los repositorios. El ensayo se ejecutó con servicios y datos locales. [Cálculo en el health indicator](../03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/monitoring/CceSwitchHealthIndicator.java) · [Definición de métricas](../03_BACKEND_SPRINGBOOT/src/main/java/pe/gob/bcrp/sigir/monitoring/SigirMetricsService.java)

## Reglas y respuesta

| Regla configurada | Ventana | Responsable de demo | Respuesta |
| --- | --- | --- | --- |
| `SigirBackendCaido` | 30 s con objetivo sin scrape | Responsable de despliegue | Verificar estado de Compose, salud de PostgreSQL y logs del backend. |
| `SigirSlaBajoUmbralBcrp` | 1 min con la estimación bajo el umbral | Operación de demo | Contrastar el dato del indicador `cceSwitch` con incidentes abiertos y la serie que recibe Prometheus. |
| `SigirIncidentesActivosCriticos` | 2 min con algún incidente abierto | Operación de demo | Revisar la cola de incidentes y su estado. La expresión cuenta abiertos de todas las severidades. |
| `SigirLatenciaHttpElevada` | 2 min con p95 superior a 500 ms | Responsable de backend | Revisar ventana del histograma, conexiones HikariCP y trazas. Repetir la medición en laboratorio con carga conocida. |

Se verificó la carga de cuatro reglas en el ensayo inicial. La regla de disponibilidad consulta `sigir_sla_disponibilidad`, mientras que la exposición observada usa `sigir_sla_disponibilidad_percent`. Las referencias a la Circular 0014-2023 en etiquetas, descripciones y nombres técnicos son históricas. Esta circular versa sobre un índice de reajuste diario y queda fuera del marco de interoperabilidad. Queda por validar el disparo de la regla de disponibilidad con el nombre exportado y un estado de prueba. Los 500 ms de alerta y los 250 ms de objetivo del benchmark corresponden a controles distintos. [Reglas versionadas](../05_DESPLIEGUE_Y_SCRIPTS/monitoring/sigir_alert_rules.yml) · [Circular 0014-2023 en El Peruano](https://spij.minjus.gob.pe/Normas/textos/020823T.pdf#page=73)

## Verificación antes de la demo

1. Consultar `/actuator/health` en el Nginx local y comprobar la conexión de base y el estado del escenario.
2. Revisar el objetivo en Prometheus y contrastar las series con `/actuator/prometheus` del entorno autorizado. Correlacionar una solicitud local con su identificador en el log.
3. Para la prueba de rendimiento, registrar versión, URL local, solicitudes, concurrencia y fecha. El ensayo anterior realizó 32 solicitudes con concurrencia 4 sobre la mezcla de rutas de API y Actuator. Reportó 32 HTTP 200, p95 de 209,1 ms, 34,23 solicitudes/s y 0 % de errores en esa muestra.
4. Ante una degradación, anotar hora, componente, medición, evidencia y acción. Mostrar afectaciones del escenario simulado con sus límites.

[Guía de despliegue](../05_DESPLIEGUE_Y_SCRIPTS/README.md) · [Herramienta de rendimiento](../05_DESPLIEGUE_Y_SCRIPTS/scripts/perf_benchmark_sigir.py) · [Registro del taller](https://github.com/frankitoromas-tech/sigir-bcrp/issues/2#issuecomment-7430465440) · [Evidencia de entrega](EVIDENCIAS_PROYECTO_FINAL.md)
