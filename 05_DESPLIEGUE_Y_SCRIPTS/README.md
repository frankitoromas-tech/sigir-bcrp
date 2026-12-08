# 🐳 05_DESPLIEGUE_Y_SCRIPTS — Orquestación con Docker Compose

Infraestructura de contenedores para despliegue automatizado, reproducible y aislado del ecosistema **SIGIR - BCRP**.

---

## 🏗️ 1. Arquitectura de Servicios Orquestados

El archivo [`docker-compose.yml`](docker-compose.yml) orquesta 3 servicios interconectados a través de una red bridge interna (`sigir_network`):

```mermaid
flowchart LR
    CLIENT["🌐 Navegador Web / Cliente NOC"]
    
    subgraph DOCKER_COMPOSE ["🐳 Docker Compose Network (sigir_network)"]
        NGINX["frontend_noc<br/>(Nginx Alpine :80)"]
        API["backend_api<br/>(Spring Boot 3 JDK 17 :8080)"]
        DB[("postgres_db<br/>(PostgreSQL 15 :5432)")]
    end

    CLIENT -->|HTTP :80| NGINX
    CLIENT -->|REST API :8080| API
    NGINX -.->|Proxy Reverso / SPA| API
    API -->|JDBC Connection Pool| DB
```

1. **`postgres_db` (PostgreSQL 15 Alpine):**
   * Persistencia en volumen nombrado `postgres_data`.
   * Inicialización automática con `01_SCHEMA_DDL_POSTGRESQL.sql` y `02_SEED_DATA_INICIAL.sql`.
   * Puerto expuesto: `5432` (restringido a loopback por seguridad).
2. **`backend_api` (Java 17 / Spring Boot 3.2.3):**
   * Construcción multi-stage en [`Dockerfile_Backend`](Dockerfile_Backend).
   * Verificación de salud (`healthcheck`) contra endpoint de Actuator.
   * Dependencia condicionada: Espera que `postgres_db` esté saludable (`service_healthy`).
   * Puerto expuesto: `8080`.
3. **`frontend_noc` (Nginx Alpine):**
   * Servidor web estático ultraliviano configurado en [`Dockerfile_Frontend`](Dockerfile_Frontend).
   * Puerto expuesto: `80`.

---

## 🚀 2. Comandos de Despliegue en 1 Paso

### Iniciar todos los servicios en segundo plano:
```bash
docker compose up -d --build
```

### Verificar estado y salud de los contenedores:
```bash
docker compose ps
```

### Consultar logs en tiempo real:
```bash
docker compose logs -f backend_api
```

### Detener los servicios preservando los datos:
```bash
docker compose down
```

### Detener y purgar volúmenes (limpieza total):
```bash
docker compose down -v
```


---

## 🛡️ 3. Pruebas Automatizadas de Calidad y Seguridad

### Auditoría de seguridad estática (secretos, SRI, cabeceras, RBAC, BD, dependencias):
```bash
python 05_DESPLIEGUE_Y_SCRIPTS/security_scan_sigir.py --json security-scan-report.json
# Verificación dinámica adicional contra un backend en ejecución:
python 05_DESPLIEGUE_Y_SCRIPTS/security_scan_sigir.py --base-url http://localhost:8080
```
Devuelve código de salida `1` si hay hallazgos de severidad ALTA (gate de CI). Detalle y observaciones en [`REPORTE_PRUEBAS_SEGURIDAD_INTEGRAL.md`](../01_DOCUMENTACION_TECNICA/REPORTE_PRUEBAS_SEGURIDAD_INTEGRAL.md).

### Suite E2E fullstack (frontend + backend/Actuator):
```bash
python 05_DESPLIEGUE_Y_SCRIPTS/test_fullstack_sigir_e2e.py --fullstack
```
