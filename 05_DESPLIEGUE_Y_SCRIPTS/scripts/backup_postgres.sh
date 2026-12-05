#!/bin/sh
set -eu

# ==============================================================================
# SIGIR - BCRP | Script de Respaldo Automatizado de Base de Datos PostgreSQL
# Genera volcado comprimido (.sql.gz) + sello de integridad SHA-256 + rotación
# ==============================================================================

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
DEPLOY_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"

POSTGRES_HOST="${POSTGRES_HOST:-127.0.0.1}"
POSTGRES_PORT="${POSTGRES_PORT:-5432}"
POSTGRES_DB="${POSTGRES_DB:-bcrp_incident_db}"
POSTGRES_USER="${POSTGRES_USER:-bcrp_admin}"
BACKUP_DIR="${BACKUP_DIR:-$DEPLOY_DIR/backups}"
LOG_DIR="${LOG_DIR:-$DEPLOY_DIR/logs/maintenance}"
RETENTION_DAYS="${BACKUP_RETENTION_DAYS:-14}"

TIMESTAMP="$(date +%Y%m%d_%H%M%S)"
BACKUP_FILE="$BACKUP_DIR/sigir_bcrp_${TIMESTAMP}.sql.gz"
SHA_FILE="${BACKUP_FILE}.sha256"
LOG_FILE="$LOG_DIR/backup_postgres.log"

mkdir -p "$BACKUP_DIR" "$LOG_DIR"

log_msg() {
  printf '%s [BACKUP] %s\n' "$(date '+%Y-%m-%d %H:%M:%S')" "$1" | tee -a "$LOG_FILE"
}

log_msg "Iniciando respaldo de BD '$POSTGRES_DB' en host '$POSTGRES_HOST:$POSTGRES_PORT'..."

if [ "${DRY_RUN:-0}" = "1" ]; then
  printf '%s\n' "-- DRY RUN SIGIR BCRP BACKUP $TIMESTAMP" | gzip -c > "$BACKUP_FILE"
else
  if command -v pg_dump >/dev/null 2>&1 && pg_isready -h "$POSTGRES_HOST" -p "$POSTGRES_PORT" -U "$POSTGRES_USER" >/dev/null 2>&1; then
    pg_dump -h "$POSTGRES_HOST" -p "$POSTGRES_PORT" -U "$POSTGRES_USER" --clean --if-exists "$POSTGRES_DB" | gzip -9 > "$BACKUP_FILE"
  elif command -v docker >/dev/null 2>&1 && docker ps --format '{{.Names}}' | grep -qx 'sigir-postgres'; then
    docker exec sigir-postgres pg_dump -U "$POSTGRES_USER" --clean --if-exists "$POSTGRES_DB" | gzip -9 > "$BACKUP_FILE"
  else
    log_msg "ERROR: PostgreSQL no accesible ni por host directo ni por contenedor sigir-postgres."
    exit 1
  fi
fi

# Generar sello criptográfico SHA-256 para verificación de integridad
(cd "$BACKUP_DIR" && sha256sum "$(basename "$BACKUP_FILE")" > "$(basename "$SHA_FILE")")
FILE_SIZE="$(wc -c < "$BACKUP_FILE" | tr -d ' ')"

if [ "$FILE_SIZE" -le 0 ]; then
  log_msg "ERROR: El archivo de respaldo generado está vacío."
  exit 1
fi

# Política de retención: eliminar backups y checksums antiguos (> N días)
find "$BACKUP_DIR" -type f \( -name "sigir_bcrp_*.sql.gz" -o -name "sigir_bcrp_*.sql.gz.sha256" \) -mtime +"$RETENTION_DAYS" -delete

log_msg "OK: Respaldo completado -> $(basename "$BACKUP_FILE") (${FILE_SIZE} bytes) | SHA-256: $(cut -d' ' -f1 "$SHA_FILE")"
