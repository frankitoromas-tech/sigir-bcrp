#!/bin/sh
set -eu

# ==============================================================================
# SIGIR - BCRP | Script de Restauración Controlada PostgreSQL con Verificación SHA-256
# Uso: ./restore_postgres.sh /ruta/al/sigir_bcrp_YYYYMMDD_HHMMSS.sql.gz [--force]
# ==============================================================================

if [ "$#" -lt 1 ]; then
  echo "Uso: $0 <archivo_backup.sql.gz> [--force]" >&2
  exit 1
fi

BACKUP_FILE="$1"
FORCE_FLAG="${2:-}"
SHA_FILE="${BACKUP_FILE}.sha256"

POSTGRES_HOST="${POSTGRES_HOST:-127.0.0.1}"
POSTGRES_PORT="${POSTGRES_PORT:-5432}"
POSTGRES_DB="${POSTGRES_DB:-bcrp_incident_db}"
POSTGRES_USER="${POSTGRES_USER:-bcrp_admin}"

if [ ! -f "$BACKUP_FILE" ]; then
  echo "ERROR: No existe el archivo de respaldo '$BACKUP_FILE'." >&2
  exit 1
fi

if [ ! -f "$SHA_FILE" ]; then
  echo "ERROR: Falta el sello criptográfico '$SHA_FILE'. Restauración abortada por seguridad." >&2
  exit 1
fi

echo "[1/3] Validando integridad criptográfica SHA-256..."
BACKUP_DIR="$(cd "$(dirname "$BACKUP_FILE")" && pwd)"
(cd "$BACKUP_DIR" && sha256sum -c "$(basename "$SHA_FILE")")

if [ "$FORCE_FLAG" != "--force" ]; then
  printf "ADVERTENCIA: Se restaurará '%s' sobre '%s'. Escriba 'SI' para confirmar: " "$BACKUP_FILE" "$POSTGRES_DB"
  read -r CONFIRMACION
  if [ "$CONFIRMACION" != "SI" ]; then
    echo "Operación cancelada por el operador."
    exit 0
  fi
fi

echo "[2/3] Ejecutando restauración en PostgreSQL..."
if command -v psql >/dev/null 2>&1 && pg_isready -h "$POSTGRES_HOST" -p "$POSTGRES_PORT" -U "$POSTGRES_USER" >/dev/null 2>&1; then
  gunzip -c "$BACKUP_FILE" | psql -v ON_ERROR_STOP=1 -h "$POSTGRES_HOST" -p "$POSTGRES_PORT" -U "$POSTGRES_USER" "$POSTGRES_DB"
elif command -v docker >/dev/null 2>&1 && docker ps --format '{{.Names}}' | grep -qx 'sigir-postgres'; then
  gunzip -c "$BACKUP_FILE" | docker exec -i sigir-postgres psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" "$POSTGRES_DB"
else
  echo "ERROR: No se encontró instancia PostgreSQL activa para restaurar." >&2
  exit 1
fi

echo "[3/3] Restauración completada e integridad validada."
