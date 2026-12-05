#!/bin/sh
set -eu

# Instala de forma idempotente las tareas cron de SIGIR - BCRP en el host Linux
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
DEPLOY_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
MARKER="# SIGIR-BCRP-MAINTENANCE-BLOCK"

TMP_CRON="$(mktemp)"
trap 'rm -f "$TMP_CRON"' EXIT

if command -v crontab >/dev/null 2>&1; then
  crontab -l 2>/dev/null | sed "/$MARKER/,/${MARKER}_END/d" > "$TMP_CRON" || true
  {
    cat "$TMP_CRON"
    echo "$MARKER"
    echo "*/5 * * * * $DEPLOY_DIR/scripts/maintenance_cleanup.sh health >> $DEPLOY_DIR/logs/maintenance/cron_health.log 2>&1"
    echo "0 2 * * * $DEPLOY_DIR/scripts/backup_postgres.sh >> $DEPLOY_DIR/logs/maintenance/cron_backup.log 2>&1"
    echo "0 3 * * 0 $DEPLOY_DIR/scripts/maintenance_cleanup.sh cleanup >> $DEPLOY_DIR/logs/maintenance/cron_weekly.log 2>&1"
    echo "${MARKER}_END"
  } | crontab -
  echo "[OK] Tareas cron registradas en crontab del usuario actual."
  crontab -l | sed -n "/$MARKER/,/${MARKER}_END/p"
else
  echo "[INFO] 'crontab' no está instalado en este host; use el contenedor 'sigir-maintenance-cron' de docker-compose.yml."
  cat "$SCRIPT_DIR/sigir-maintenance.cron"
fi
