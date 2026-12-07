# PLAN DE MONITOREO Y OBSERVABILIDAD — SIGIR-BCRP
**Sistema Integral de Gestión de Incidentes Regulatorios para Pagos Digitales**  
**Documento Técnico Oficial — Proyecto Final (Semana 18 | Hito Monitoreo 90%–100%)**  
**Autores:** Frank Emiliano Vargas Huamán (`@frankitoromas-tech`), Fernando Alber Alfredo Romero Requejo (`@Limitend`), Joel Leonardo Olaya Vivas (`@Leo95O`)  
**Última Actualización:** Diciembre de 2026  

---

## 1. INTRODUCCIÓN Y OBJETIVOS

### 1.1 Propósito
El presente documento define la arquitectura de observabilidad, las políticas de **logs estructurados**, las herramientas de **salud del sistema (*health tools*)** y **rendimiento (*performance tools*)**, el catálogo de **métricas clave (KPIs)** y la matriz de alertamiento del **Plan de Monitoreo y Observabilidad** del sistema **SIGIR - BCRP**. Su implementación asegura visibilidad operacional en tiempo real y el cumplimiento del Acuerdo de Nivel de Servicio (SLA $\ge 99.90\%$) estipulado por la **Circular BCRP N° 0014-2023** (Reglamento del Sistema de Liquidación Bruta en Tiempo Real — LBTR y Cámara de Compensación Electrónica — CCE) para las transferencias inmediatas interbancarias (`BCP Yape`, `BBVA / Interbank Plin`, `Caja Cusco`, `Caja de los Andes` y `Switch Central CCE`).

### 1.2 Objetivos de Observabilidad
* **Detección Temprana (MTTD):** Reducir el Tiempo Medio de Detección a menos de 30 segundos ($MTTD < 30\text{ s}$) mediante sondeo asíncrono concurrente (`TelemetriaWorker` con `ExecutorService` cada 30s).
* **Resolución Eficiente (MTTR):** Mantener un Tiempo Medio de Recuperación inferior a 120 minutos ($MTTR < 120\text{ min}$) apoyado en trazabilidad de incidentes y alertas automatizadas.
* **No Repudio y Trazabilidad Forense:** Correlacionar cada petición HTTP y transacción con un identificador único de traza (`traceId`) propagado mediante `CorrelationIdFilter` (MDC SLF4J + cabecera `X-Correlation-Id`) y sellado criptográfico SHA-256.
* **Salud, Rendimiento y Transparencia NOC:** Exponer indicadores de salud en `/actuator/health`, métricas en tiempo real hacia Prometheus (`/actuator/prometheus`), pruebas reproducibles de latencia `p95`/`TPS` y consola visual NOC (`04_FRONTEND_UI/index.html`).

---

## 2. ARQUITECTURA DE OBSERVABILIDAD Y TELEMETRÍA

La observabilidad de **SIGIR - BCRP** combina tres pilares implementados sobre **Java 17 LTS** y **Spring Boot 3.3.3**: **Logs Estructurados (`Logback` + MDC)**, **Health Tools (`Spring Boot Actuator` + `CceSwitchHealthIndicator`)** y **Performance Tools (`Micrometer` + `Prometheus v2.53.0` + `perf_benchmark_sigir.py` / `k6`)**.

```mermaid
flowchart LR
    CLIENT["Navegador NOC / Clientes REST"] -->|HTTP + X-Correlation-Id| NGINX["Nginx Proxy (:8081)"]
    NGINX -->|/api/* y /actuator/*| FILTER["CorrelationIdFilter (MDC traceId/usuario)"]

    subgraph BACKEND ["Backend Spring Boot 3.3.3 (:8080)"]
        FILTER --> API["Controladores & Servicios (IncidenteService, SftReportService)"]
        WORKER["TelemetriaWorker (Polling 30s)"] --> API
        API --> METRICS["SigirMetricsService (Micrometer MeterRegistry)"]
        HEALTH["CceSwitchHealthIndicator (/actuator/health)"] --> DB[("PostgreSQL 15 (:5432)")]
        API --> LOGBACK["Logback Engine (logback-spring.xml)"]
    end

    METRICS -->|Scrape c/ 10s /actuator/prometheus| PROM["Prometheus Server v2.53.0 (:9090)"]
    PROM -->|Evalúa sigir_alert_rules.yml| ALERTS["Alertas SLA & Latencia NOC"]
    LOGBACK -->|NDJSON Rotativo| LOGVOL[("Volumen sigir_backend_logs (/app/logs)")]
    CRON["Contenedor Cron (sigir-maintenance-cron)"] -->|Probe HTTP c/ 5 min| HEALTH
    PERF["Performance Tools (perf_benchmark_sigir.py / k6)"] -->|Prueba carga p50/p95/p99| NGINX
```

### 2.1 Componentes Reales Implementados en el Sistema

| Pilar | Componente / Archivo en Repositorio | Función Técnica |
| :--- | :--- | :--- |
| **Logs Estructurados** | `03_BACKEND_SPRINGBOOT/src/main/resources/logback-spring.xml` | Configura consola legible y appenders rotativos en archivo (`sigir-bcrp-backend.log` en NDJSON y `sigir-bcrp-backend-errors.log` filtrado por `ERROR`). |
| **Trazabilidad MDC** | `pe.gob.bcrp.sigir.monitoring.CorrelationIdFilter` | Asigna `traceId` único por solicitud, resuelve `usuario` autenticado vía `HandlerInterceptor` y retorna cabecera `X-Correlation-Id`. |
| **Health Tool** | `pe.gob.bcrp.sigir.monitoring.CceSwitchHealthIndicator` | Expone el componente `cceSwitch` en `/actuator/health` junto a `db` (PostgreSQL), `diskSpace`, `livenessState` y `readinessState`. |
| **Métricas Negocio & JVM** | `pe.gob.bcrp.sigir.monitoring.SigirMetricsService` | Registra `Counter`, `Timer` y `Gauge` propios (`sigir_*`) sobre `MeterRegistry` hacia `/actuator/prometheus`. |
| **Recolección & Alertas** | `05_DESPLIEGUE_Y_SCRIPTS/monitoring/prometheus.yml` y `sigir_alert_rules.yml` | Servicio `sigir-prometheus` (`prom/prometheus:v2.53.0`) realiza scrape cada `10s` y evalúa 4 reglas de alerta normativa BCRP. |
| **Performance Tools** | `05_DESPLIEGUE_Y_SCRIPTS/scripts/perf_benchmark_sigir.py` y `monitoring/k6_load_test.js` | Ejecutan pruebas concurrentes HTTP midiendo `throughput_rps`, `error_rate_pct` y percentiles `p50`, `p95`, `p99` contra umbral `< 250ms`. |
| **Monitoreo Programado Cron** | `05_DESPLIEGUE_Y_SCRIPTS/scripts/maintenance_cleanup.sh` (`health`) | Ejecutado cada 5 minutos por `sigir-maintenance-cron` para validar disponibilidad `/actuator/health` y estado `pg_isready`. |

---

## 3. ESTÁNDAR DE LOGS ESTRUCTURADOS (LOGGING POLICY)

La configuración de [`logback-spring.xml`](../03_BACKEND_SPRINGBOOT/src/main/resources/logback-spring.xml) garantiza separación de niveles por paquete, trazabilidad MDC y rotación automática sin riesgo de saturación de disco.

### 3.1 Niveles de Logging y Configuración por Paquete

| Nivel | Política de Uso en SIGIR-BCRP | Paquetes / Loggers Configurados | Ejemplo de Disparo |
| :--- | :--- | :--- | :--- |
| **`ERROR`** | Fallo crítico que impide persistencia, excepción no controlada o ruptura de canal regulado. Se duplica en `sigir-bcrp-backend-errors.log`. | `root` + `ERROR_FILE` (`ThresholdFilter`) | Fallo de conexión PostgreSQL, error inesperado `500` capturado por `GlobalExceptionHandler`. |
| **`WARN`** | Degradación operativa recuperable, timeouts de pasarelas bancarias o advertencias HTTP web. | `org.springframework.web=WARN`, `org.hibernate.SQL=WARN`, `TelemetriaWorker` | `Timeout o Conexión Rechazada en API` detectado durante sondeo CCE (`¡ALERTA BCRP!`). |
| **`INFO`** | Eventos auditables del ciclo de vida: inicio del sistema, tráfico HTTP REST, cambios de estado de incidentes y compilación SFT. | `pe.gob.bcrp.sigir=INFO`, `pe.gob.bcrp.sigir.security=INFO`, `com.zaxxer.hikari=INFO`, `CorrelationIdFilter` | `HTTP GET /api/v1/entidades -> status=200 duracionMs=349`, creación/mitigación de ticket, hash SHA-256 SFT. |
| **`DEBUG`** | Diagnóstico detallado del worker de sondeo para evitar duplicidad de incidentes e inspeccionar respuestas saludables. | `pe.gob.bcrp.sigir.worker=DEBUG` | `Iniciando sondeo paralelo de salud...`, `Entidad BCP (Yape) saludable. Status: 200 OK`. |

### 3.2 Estructura Real Emitida en Archivo NDJSON (`STRUCTURED_FILE`)

Cada línea registrada en `${SIGIR_LOG_DIR}/sigir-bcrp-backend.log` utiliza el patrón JSON definido en `logback-spring.xml` enriquecido con MDC (`traceId` y `usuario`):

```json
{
  "timestamp": "2026-12-05T02:40:47.133Z",
  "level": "INFO ",
  "service": "sigir-bcrp-backend",
  "traceId": "fa9e9b4b-380",
  "usuario": "supervisor.bcrp",
  "thread": "http-nio-8080-exec-7",
  "logger": "p.g.b.s.m.CorrelationIdFilter",
  "message": "HTTP GET /api/v1/entidades -> status=200 duracionMs=349"
}
```

### 3.3 Política de Rotación y Retención Implementada
* **Bitácora General (`STRUCTURED_FILE`):** Archivo activo `sigir-bcrp-backend.log` dentro de `${SIGIR_LOG_DIR}` (`/app/logs` en Docker, volumen nombrado `sigir_backend_logs`). Rotación con `SizeAndTimeBasedRollingPolicy` cada día o al superar **`10 MB`**, comprimido en `archived/sigir-bcrp-backend-%d{yyyy-MM-dd}.%i.log.gz`, retención máxima de **30 días** y tope global de **500 MB**.
* **Bitácora Crítica (`ERROR_FILE`):** Archivo dedicado `sigir-bcrp-backend-errors.log` filtrado a nivel `ERROR`, rotación de **`10 MB`** / diario y retención extendida de **60 días**.
* **Poda Automática:** Complementada semanalmente por `maintenance_cleanup.sh cleanup` ejecutado vía cron los domingos a las `03:00 AM PET`.

---

## 4. DICCIONARIO DE MÉTRICAS CLAVE, HEALTH CHECKS Y RENDIMIENTO

El sistema expone métricas estandarizadas en `/actuator/health`, `/actuator/metrics` y `/actuator/prometheus` bajo las etiquetas globales `application="sigir-bcrp-backend"` y `normativa="circular-bcrp-0014-2023"`.

### 4.1 KPIs de Negocio y Regulación (`SigirMetricsService` & `CceSwitchHealthIndicator`)

| Identificador | Nombre de la Métrica | Identificador Real Prometheus / Actuator | Umbral / Meta Regulatoria | Frecuencia |
| :--- | :--- | :--- | :--- | :--- |
| **`KPI-NEG-01`** | **Incidentes Registrados (Manual/Auto)** | `sigir_incidentes_creados_total{origen="MANUAL_OPERADOR\|AUTOMATICO"}` | Trazabilidad 100% ante contingencias | Por evento |
| **`KPI-NEG-02`** | **Latencia de Sondeo CCE** | `sigir_telemetria_sondeo_duracion_seconds{quantile="0.5\|0.95\|0.99"}` | `p95 < 0.25s` (óptimo `< 25 ms` en LAN BCRP) | Cada 30 s |
| **`KPI-NEG-03`** | **Incidentes Abiertos Activos** | `sigir_incidentes_activos` | `0` en operación nominal | Continuo |
| **`KPI-NEG-04`** | **Disponibilidad SLA Operativa** | `sigir_sla_disponibilidad_percent` (expuesto también en `/actuator/health` -> `cceSwitch.details.slaEstimadoPorcentaje`) | **$\ge 99.90\%$** (`cumpleUmbralBcrp=true`) | Continuo |
| **`KPI-NEG-05`** | **Reportes SFT Compilados SHA-256** | `sigir_reportes_sft_compilados_total` | 100% sellados con digest de 64 hex | Por lote SFT |

### 4.2 KPIs Técnicos de Salud, JVM, Pool BD y Rendimiento HTTP

| Identificador | Métrica de Infraestructura / Rendimiento | Métrica Prometheus / Endpoint Real | Umbral Operativo / Evidencia |
| :--- | :--- | :--- | :--- |
| **`KPI-TEC-01`** | **Salud Integral & Switch CCE** | `GET /actuator/health` (`status`, `components.db`, `components.cceSwitch`, `components.diskSpace`, `livenessState`, `readinessState`) | **`UP`** (PostgreSQL + Switch CCE activos) |
| **`KPI-TEC-02`** | **Uso de Heap JVM** | `jvm_memory_used_bytes{area="heap"} / jvm_memory_max_bytes{area="heap"}` | **$< 80\%$** de capacidad asignada |
| **`KPI-TEC-03`** | **Pool de Conexiones HikariCP** | `hikaricp_connections_active` / `hikaricp_connections_pending` | Activas $< 80\%$, pendientes $= 0$ |
| **`KPI-TEC-04`** | **Latencia HTTP p95 & Throughput API** | `http_server_requests_seconds_bucket` + `perf_benchmark_sigir.py` / `k6_load_test.js` | **p95 $< 250\text{ ms}$**, error rate $= 0.0\%$ (Medido vía Nginx `:8081`: `p95 = 209.1 ms`, `34.23 req/s`) |
| **`KPI-TEC-05`** | **Disponibilidad de Scrape Prometheus** | `up{job="sigir-bcrp-backend"}` | **`1`** (Scrape continuo cada `10s`) |

---

## 5. MATRIZ DE ALERTAMIENTO Y RESPUESTA NOC

Las reglas automatizadas se encuentran definidas en [`05_DESPLIEGUE_Y_SCRIPTS/monitoring/sigir_alert_rules.yml`](../05_DESPLIEGUE_Y_SCRIPTS/monitoring/sigir_alert_rules.yml) y son evaluadas continuamente por Prometheus (`evaluation_interval: 15s`).

### 5.1 Reglas Prometheus Activas y Procedimientos de Escalamiento

| Regla Prometheus (`sigir_alert_rules.yml`) | Severidad | Expresión PromQL / Ventana | Responsable | Procedimiento de Respuesta NOC |
| :--- | :---: | :--- | :--- | :--- |
| **`SigirBackendCaido`** | `CRITICAL` | `up{job="sigir-bcrp-backend"} == 0` (`for: 30s`) | DevOps / Líder Técnico NOC | 1. Revisar `/actuator/health` y estado `docker compose ps`.<br>2. Inspeccionar `sigir-bcrp-backend-errors.log`.<br>3. Reiniciar servicio o desplegar última imagen estable (`deploy_sigir.sh`). |
| **`SigirSlaBajoUmbralBcrp`** | `CRITICAL` | `sigir_sla_disponibilidad_percent < 99.90` (`for: 1m`) | Supervisor BCRP & Operador NOC | 1. Verificar incidente crítico abierto en Consola NOC.<br>2. Confirmar conmutación al canal alternativo CCE.<br>3. Compilar reporte SFT regulatorio y notificar al delegado de la entidad afectada. |
| **`SigirIncidentesActivosCriticos`** | `WARNING` | `sigir_incidentes_activos > 0` (`for: 2m`) | Operador NOC / Mesa de Ayuda | 1. Atender ticket en Consola NOC (`REGISTRADO` $\rightarrow$ `EN_EVALUACION` $\rightarrow$ `EN_MITIGACION`).<br>2. Registrar comentarios técnicos en el historial inmutable. |
| **`SigirLatenciaHttpElevada`** | `WARNING` | `histogram_quantile(0.95, sum(rate(http_server_requests_seconds_bucket[5m])) by (le)) > 0.5` (`for: 2m`) | Arquitecto Backend / DBA | 1. Ejecutar `perf_benchmark_sigir.py` para aislar endpoint lento.<br>2. Revisar métricas `hikaricp_connections_*` y ejecutar `maintenance_cleanup.sh cleanup` (`VACUUM ANALYZE`). |

---

## 6. REFERENCIACIÓN Y VERIFICACIÓN OPERATIVA

* **Índice Técnico de Entregables:** [`01_DOCUMENTACION_TECNICA/README.md`](README.md)
* **Guía Maestra del Repositorio:** [`README.md`](../README.md)
* **Arquitectura Docker & Scripts de Observabilidad:** [`05_DESPLIEGUE_Y_SCRIPTS/docker-compose.yml`](../05_DESPLIEGUE_Y_SCRIPTS/docker-compose.yml), [`prometheus.yml`](../05_DESPLIEGUE_Y_SCRIPTS/monitoring/prometheus.yml), [`sigir_alert_rules.yml`](../05_DESPLIEGUE_Y_SCRIPTS/monitoring/sigir_alert_rules.yml) y [`perf_benchmark_sigir.py`](../05_DESPLIEGUE_Y_SCRIPTS/scripts/perf_benchmark_sigir.py).

### Comandos Rápidos de Validación de Monitoreo
```bash
# 1. Consultar estado de salud integral (Switch CCE + PostgreSQL + Disco)
curl -s http://localhost:8080/actuator/health

# 2. Consultar métricas crudas para Prometheus
curl -s http://localhost:8080/actuator/prometheus | grep "^sigir_"

# 3. Ejecutar herramienta de rendimiento (p50 / p95 / p99 / TPS)
python3 05_DESPLIEGUE_Y_SCRIPTS/scripts/perf_benchmark_sigir.py --base-url http://127.0.0.1:8081 --requests 32 --concurrency 4
```

---
**SIGIR-BCRP — Banco Central de Reserva del Perú**  
*Garantizando la continuidad, trazabilidad e inmutabilidad del sistema nacional de pagos digitales.*
