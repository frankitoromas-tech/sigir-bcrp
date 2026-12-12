# 🗄️ 02_BASE_DE_DATOS — Modelo Relacional e Inmutabilidad Forense (PostgreSQL 15)

Scripts DDL y de inicialización del modelo de datos para el proyecto **SIGIR - BCRP**, diseñado bajo **Tercera Forma Normal (3FN)** y principios de **Defensa en Profundidad**.

---

## 🏛️ 1. Estructura de Tablas Normalizadas

| Tabla | Propósito y Descripción | Restricciones de Integridad |
| :--- | :--- | :--- |
| `entidades_financieras` | Catálogo oficial de entidades reguladas (BCP, BBVA, Interbank, etc.). | `PRIMARY KEY (id)`, `UNIQUE (codigo_bcrp)`. |
| `incidentes` | Registro formal de contingencias y tickets normativos. | `PRIMARY KEY (id)`, `UNIQUE (codigo_ticket)`, `FK (entidad_id)`. |
| `historial_estados` | Bitácora inmutable de transiciones de ciclo de vida del ticket. | `PRIMARY KEY (id)`, `FK (incidente_id)`, **Inmutable (Append-Only)**. |
| `reportes_regulatorios_bcrp` | Metadata de lotes normativos generados y sellados con SHA-256. | `PRIMARY KEY (id)`, `UNIQUE (codigo_reporte)`. |
| `usuarios_app` | Cuentas locales del prototipo con contraseña BCrypt, rol, estado activo y cambio de contraseña inicial. | `PRIMARY KEY (id)`, correo normalizado único, rol restringido. |
| `solicitudes_usuarios` | Altas pendientes de aprobación administrativa. | Correo normalizado único. La decisión elimina la solicitud y conserva el evento. |
| `audit_events` | Eventos de autenticación y cambios de negocio originados por SIGIR. | Sin clave foránea de actor; índices por fecha, actor y tipo; append-only en PostgreSQL. |

---

## 🔒 2. Inmutabilidad Histórica a Nivel de Motor (Disparador PL/pgSQL)

Para auditorías forenses del BCRP, la bitácora `historial_estados` prohíbe cualquier mutación física. Un intento de ejecutar `UPDATE` o `DELETE` es interceptado a nivel de motor SQL:

```sql
CREATE OR REPLACE FUNCTION fn_historial_estado_append_only()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'VIOLACIÓN REGULATORIA BCRP: La tabla historial_estados es estrictamente APPEND-ONLY.'
    USING ERRCODE = '55000';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_historial_estado_inmutable
BEFORE UPDATE OR DELETE ON historial_estados
FOR EACH ROW EXECUTE FUNCTION fn_historial_estado_append_only();
```

---

## ⚡ 3. Control de Concurrencia (Regla RN-01: Índice Parcial Único)

Para impedir condiciones de carrera donde múltiples hilos intenten abrir más de un ticket simultáneo para una entidad caída, se aplica un índice parcial condicional:

```sql
CREATE UNIQUE INDEX idx_incidente_abierto_unico
ON incidentes(entidad_id)
WHERE estado IN ('REGISTRADO', 'EN_EVALUACION', 'EN_MITIGACION');
```

---

## 🚀 4. Ejecución y Carga de Datos

### Cuentas locales y migración incremental

Flyway aplica las migraciones V1 a V4 cuando inicias el backend. V1 crea `usuarios_app`, V2 crea `audit_events`, V3 aplica el disparador de auditoría en PostgreSQL y V4 crea `solicitudes_usuarios`. La solicitud conserva un hash BCrypt hasta que ADMIN decide. La aprobación y el registro del evento se guardan en la misma transacción. La bitácora guarda IP de origen para los eventos de acceso y solicitud previstos por la aplicación. Para actualizar una base existente, usa el [procedimiento de respaldo](../01_DOCUMENTACION_TECNICA/PLAN_MANTENIMIENTO_Y_BACKUPS.md) y la [guía de migración](../05_DESPLIEGUE_Y_SCRIPTS/README.md#migración-de-cuentas-en-una-base-existente).

Los siguientes comandos sirven para preparar una base nueva de demostración; no son el procedimiento para actualizar una base persistente:

```bash
# Crear base de datos
psql -U postgres -c "CREATE DATABASE bcrp_incident_db;"

# Ejecutar esquema DDL
psql -U postgres -d bcrp_incident_db -f 01_SCHEMA_DDL_POSTGRESQL.sql

# Insertar datos semilla iniciales
psql -U postgres -d bcrp_incident_db -f 02_SEED_DATA_INICIAL.sql
```
Para detalles de cada columna y tipo de dato, consulte [`DICCIONARIO_DE_DATOS.md`](DICCIONARIO_DE_DATOS.md).

