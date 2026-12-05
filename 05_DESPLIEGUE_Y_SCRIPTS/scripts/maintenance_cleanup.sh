#!/bin/sh
set -eu

# ==============================================================================
# SIGIR - BCRP | Script de Mantenimiento Preventivo, Limpieza de Logs y Sondeo Salud
# Modos:
#   health   -> Verifica disponibilidad de API (/actuator/health) y PostgreSQL
#   cleanup  -> Ejecuta VACUUM ANALYZE, poda de logs >30d y control de disco
# ==============================================================================

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
DEPLOY_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"

MODE="${1:-cleanup}"
POSTGRES_HOST="${POSTGRES_HOST:-127.0.0.1}"
POSTGRES_PORT="${POSTGRES_PORT:-5432}"
POSTGRES_DB="${POSTGRES_DB:-bcrp_incident_db}"
POSTGRES_USER="${POSTGRES_USER:-bcrp_admin}"
LOG_DIR="${LOG_DIR:-$DEPLOY_DIR/logs}"
SIGIR_HEALTH_URL="${SIGIR_HEALTH_URL:-http://127.0.0.1:8080/actuator/health}"
MAINT_LOG="$LOG_DIR/maintenance/maintenance_ops.log"

mkdir -p "$LOG_DIR/maintenance"

log_op() {
  printf '%s [MAINT-%s] %s\n' "$(date '+%Y-%m-%d %H:%M:%S')" "$MODE" "$1" | tee -a "$MAINT_LOG"
}

check_health() {
  if command -v wget >/dev/null 2>&1 && wget -qO- "$SIGIR_HEALTH_URL" >/dev/null 2>&1; then
    log_op "HEALTH OK: API SIGIR responde saludable en $SIGIR_HEALTH_URL"
  elif command -v curl >/dev/null 2>&1 && curl -fsS "$SIGIR_HEALTH_URL" >/dev/null 2>&1; then
    log_op "HEALTH OK: API SIGIR responde saludable en $SIGIR_HEALTH_URL"
  else
    log_op "WARN: Endpoint $SIGIR_HEALTH_URL no respondió durante el sondeo cron."
  fi

  if command -v pg_isready >/dev/null 2>&1 && pg_isready -h "$POSTGRES_HOST" -p "$POSTGRES_PORT" -U "$POSTGRES_USER" >/dev/null 2>&1; then
    log_op "DB OK: PostgreSQL activo en $POSTGRES_HOST:$POSTGRES_PORT"
  elif command -v docker >/dev/null 2>&1 && docker ps --format '{{.Names}}' | grep -qx 'sigir-postgres'; then
    log_op "DB OK: Contenedor sigir-postgres activo"
  else
    log_op "WARN: PostgreSQL no detectado en el entorno actual."
  fi
}

run_cleanup() {
  # 1. Control de uso de disco
  DISK_PCT="$(df -P "$DEPLOY_DIR" | awk 'NR==2 {gsub("%",""); print $5}')"
  log_op "Uso de disco actual: ${DISK_PCT}% (Umbral alerta: 85%)"

  # 2. Poda de archivos de log comprimidos antiguos (> 30 días)
  REMOVED_COUNT="$(find "$LOG_DIR" -type f -name "*.gz" -mtime +30 -print -delete 2>/dev/null | wc -l | tr -d ' ')"
  log_op "Rotación/limpieza de logs antiguos (>30d): ${REMOVED_COUNT} archivo(s) purgado(s)."

  # 3. Optimización estadística PostgreSQL (VACUUM ANALYZE)
  if [ "${DRY_RUN:-0}" != "1" ]; then
    if command -v psql >/dev/null 2>&1 && pg_isready -h "$POSTGRES_HOST" -p "$POSTGRES_PORT" -U "$POSTGRES_USER" >/dev/null 2>&1; then
      psql -h "$POSTGRES_HOST" -p "$POSTGRES_PORT" -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "VACUUM ANALYZE;" >/dev/null
      log_op "PostgreSQL VACUUM ANALYZE ejecutado exitosamente en '$POSTGRES_DB'."
    elif command -v docker >/dev/null 2>&1 && docker ps --format '{{.Names}}' | grep -qx 'sigir-postgres'; then
      docker exec sigir-postgres psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "VACUUM ANALYZE;" >/dev/null
      log_op "PostgreSQL VACUUM ANALYZE ejecutado vía contenedor sigir-postgres."
    else
      log_op "OMITIDO: PostgreSQL no en ejecución para VACUUM ANALYZE."
    fi
  else
    log_op "DRY_RUN=1: Simulación de mantenimiento completada sin errores."
  fi
}

case "$MODE" in
  health)
    check_health
    ;;
  cleanup)
    check_health
    run_cleanup
    ;;
  *)
    echo "Modo inválido: $MODE (use 'health' o 'cleanup')" >&2
    exit 1
    ;;
esac
