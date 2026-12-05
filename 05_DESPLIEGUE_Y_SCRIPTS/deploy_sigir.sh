#!/bin/sh
set -eu

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
BACKEND_DIR="$ROOT_DIR/03_BACKEND_SPRINGBOOT"

MODE="${1:-docker}"

echo "=========================================================================="
echo " SIGIR - BCRP | Orquestador de Despliegue Automatizado"
echo " Modo seleccionado: $MODE"
echo "=========================================================================="

echo "[1/3] Compilando artefacto Maven y ejecutando suite de pruebas..."
cd "$BACKEND_DIR"
mvn clean package -B

JAR_PATH="$BACKEND_DIR/target/sigir-backend-1.0.0-SNAPSHOT.jar"
if [ ! -f "$JAR_PATH" ]; then
  echo "ERROR: No se generó el JAR ejecutable en $JAR_PATH" >&2
  exit 1
fi
echo "[OK] Artefacto Maven compilado: $JAR_PATH"

if [ "$MODE" = "local" ]; then
  echo "[2/3] Iniciando backend Spring Boot en perfil local (H2 PostgreSQL mode)..."
  mkdir -p "$ROOT_DIR/05_DESPLIEGUE_Y_SCRIPTS/logs/backend"
  RUN_JAR="/tmp/sigir-backend-local.jar"
  cp "$JAR_PATH" "$RUN_JAR"
  SIGIR_LOG_DIR="$ROOT_DIR/05_DESPLIEGUE_Y_SCRIPTS/logs/backend" \
    java -jar "$RUN_JAR" --spring.profiles.active=local
else
  echo "[2/3] Levantando stack completa con Docker Compose..."
  cd "$SCRIPT_DIR"
  mkdir -p backups logs/backend logs/maintenance
  docker compose up -d --build

  echo "[3/3] Verificando estado de salud del ecosistema SIGIR..."
  docker compose ps
  echo ""
  echo "Consola NOC Frontend : http://localhost:${FRONTEND_PORT:-8081}"
  echo "API & Swagger UI     : http://localhost:${BACKEND_PORT:-8080}/swagger-ui.html"
  echo "Actuator Health      : http://localhost:${BACKEND_PORT:-8080}/actuator/health"
  echo "Prometheus Metrics   : http://localhost:${PROMETHEUS_PORT:-9090}"
fi
