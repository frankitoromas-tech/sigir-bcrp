#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
===============================================================================
AUDITORÍA AUTOMATIZADA DE SEGURIDAD FULLSTACK — SIGIR - BCRP (Issue #5)
===============================================================================
Responsable: Joel Leonardo Olaya Vivas (@Leo95O) — Ingeniero de Software & QA

Revisión estática del repositorio (sin dependencias externas, solo stdlib):
  SEC-01  Secretos y credenciales versionadas (claves privadas, tokens, .env)
  SEC-02  Integridad SRI de scripts y estilos servidos desde CDN externos
  SEC-03  Cabeceras HTTP de seguridad en Nginx y meta-cabeceras del frontend
  SEC-04  Control de acceso RBAC y endpoints públicos en SecurityConfig
  SEC-05  Hash de contraseñas, CORS y manejo de errores 401/403 (RFC 7807)
  SEC-06  Base de datos: bitácora append-only y puerto PostgreSQL en loopback
  SEC-07  Dependencias Maven: versiones fijas y plugins de calidad (JaCoCo)

Modo dinámico opcional (--base-url): verifica cabeceras reales y el rechazo
401 del API contra un backend en ejecución.

Severidades: ALTA (rompe el gate, exit 1) · MEDIA · BAJA · INFO · OK.

Uso:
  python 05_DESPLIEGUE_Y_SCRIPTS/security_scan_sigir.py
  python 05_DESPLIEGUE_Y_SCRIPTS/security_scan_sigir.py --json reporte.json
  python 05_DESPLIEGUE_Y_SCRIPTS/security_scan_sigir.py --base-url http://localhost:8080
===============================================================================
"""

import argparse
import json
import re
import subprocess
import sys
import urllib.error
import urllib.request
from dataclasses import asdict, dataclass
from pathlib import Path
from typing import List, Optional

if sys.platform == "win32":
    try:
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    except Exception:
        pass

REPO = Path(__file__).resolve().parent.parent
SEVERIDADES = ["ALTA", "MEDIA", "BAJA", "INFO", "OK"]

# Credenciales de demostración documentadas: se reportan como hallazgo MEDIA
# (no rompen el gate) porque son conocidas y solo aplican al entorno local.
CREDENCIALES_DEMO_CONOCIDAS = {"Bcrp2026!", "admin_bcrp_secret", "postgres"}


@dataclass
class Hallazgo:
    control: str
    severidad: str
    titulo: str
    evidencia: str
    recomendacion: str = ""


def archivos_versionados() -> List[Path]:
    """Lista los archivos rastreados por Git (o todo el árbol si Git no está disponible)."""
    try:
        salida = subprocess.run(
            ["git", "ls-files", "-z"], cwd=REPO, capture_output=True, check=True
        ).stdout.decode("utf-8", "replace")
        return [REPO / p for p in salida.split("\0") if p]
    except Exception:
        return [p for p in REPO.rglob("*") if p.is_file() and ".git" not in p.parts]


def leer(path: Path) -> str:
    try:
        return path.read_text(encoding="utf-8", errors="replace")
    except Exception:
        return ""


def rel(path: Path) -> str:
    return path.relative_to(REPO).as_posix()


# ---------------------------------------------------------------------------
# SEC-01 Secretos
# ---------------------------------------------------------------------------
PATRONES_SECRETOS = [
    ("Clave privada PEM", re.compile(r"-----BEGIN (?:RSA |EC |OPENSSH |DSA )?PRIVATE KEY-----")),
    ("AWS Access Key", re.compile(r"\bAKIA[0-9A-Z]{16}\b")),
    ("Token de GitHub", re.compile(r"\bgh[pousr]_[A-Za-z0-9]{36,}\b")),
    ("Token de Slack", re.compile(r"\bxox[baprs]-[A-Za-z0-9-]{10,}\b")),
    ("Clave de API de Google", re.compile(r"\bAIza[0-9A-Za-z_\-]{35}\b")),
]
EXT_TEXTO = {".java", ".yml", ".yaml", ".properties", ".xml", ".js", ".html", ".py", ".sh",
             ".sql", ".md", ".json", ".conf", ".env", ".cron", ".example", ".txt"}


def control_secretos(archivos: List[Path]) -> List[Hallazgo]:
    hallazgos: List[Hallazgo] = []
    for f in archivos:
        if f.name == ".env" or (f.name.startswith(".env") and not f.name.endswith(".example")):
            hallazgos.append(Hallazgo("SEC-01", "ALTA", "Archivo .env versionado", rel(f),
                                      "Eliminarlo del repositorio y rotar los valores."))
        if f.suffix.lower() not in EXT_TEXTO and not f.name.startswith("Dockerfile"):
            continue
        if f.resolve() == Path(__file__).resolve():
            continue
        texto = leer(f)
        for nombre, patron in PATRONES_SECRETOS:
            for m in patron.finditer(texto):
                linea = texto.count("\n", 0, m.start()) + 1
                hallazgos.append(Hallazgo("SEC-01", "ALTA", f"{nombre} expuesta", f"{rel(f)}:{linea}",
                                          "Retirar el secreto, rotarlo y usar variables de entorno."))

    # Credenciales de demostración embebidas en código/configuración del backend
    for f in archivos:
        if "03_BACKEND_SPRINGBOOT/src/main" not in rel(f):
            continue
        texto = leer(f)
        for demo in CREDENCIALES_DEMO_CONOCIDAS:
            patron = re.compile(r"(password|PASS|encode)\W{0,6}[\"(:]?\s*[\"']?" + re.escape(demo))
            for m in patron.finditer(texto):
                linea = texto.count("\n", 0, m.start()) + 1
                hallazgos.append(Hallazgo(
                    "SEC-01", "MEDIA", "Credencial de demostración embebida",
                    f"{rel(f)}:{linea} (valor conocido de entorno local)",
                    "Externalizar a variables de entorno y desactivar usuarios en memoria fuera del perfil local."))
    if not any(h.severidad == "ALTA" for h in hallazgos):
        hallazgos.append(Hallazgo("SEC-01", "OK", "Sin claves privadas, tokens ni .env versionados",
                                  f"{len(archivos)} archivos revisados"))
    return hallazgos


# ---------------------------------------------------------------------------
# SEC-02 SRI en CDN
# ---------------------------------------------------------------------------
RE_SCRIPT = re.compile(r"<script\b[^>]*\bsrc=\"(https?://[^\"]+)\"[^>]*>", re.I)
RE_LINK_CSS = re.compile(r"<link\b[^>]*rel=\"stylesheet\"[^>]*href=\"(https?://[^\"]+)\"[^>]*>", re.I)


def control_sri(archivos: List[Path]) -> List[Hallazgo]:
    hallazgos: List[Hallazgo] = []
    con_sri, sin_sri = 0, {}
    for f in archivos:
        if f.suffix.lower() != ".html" or "04_FRONTEND_UI" not in rel(f):
            continue
        texto = leer(f)
        for m in RE_SCRIPT.finditer(texto):
            url, etiqueta = m.group(1), m.group(0)
            if "integrity=" in etiqueta:
                con_sri += 1
            else:
                sin_sri.setdefault(url, []).append(f.name)
    for url, paginas in sorted(sin_sri.items()):
        flotante = "@latest" in url or not re.search(r"@\d|/\d+\.\d+", url)
        hallazgos.append(Hallazgo(
            "SEC-02", "MEDIA", "Script de CDN sin integridad SRI" + (" y con versión flotante" if flotante else ""),
            f"{url} en {', '.join(sorted(set(paginas)))}",
            "Fijar la versión y agregar integrity=\"sha384-...\" crossorigin=\"anonymous\", o servirlo localmente."))
    hallazgos.append(Hallazgo("SEC-02", "OK" if con_sri else "INFO", "Scripts de CDN con SRI",
                              f"{con_sri} etiquetas <script> externas con atributo integrity"))
    return hallazgos


# ---------------------------------------------------------------------------
# SEC-03 Cabeceras HTTP
# ---------------------------------------------------------------------------
CABECERAS_NGINX = {
    "X-Frame-Options": "ALTA",
    "X-Content-Type-Options": "ALTA",
    "Referrer-Policy": "MEDIA",
    "Permissions-Policy": "BAJA",
    "Content-Security-Policy": "MEDIA",
}


def control_cabeceras() -> List[Hallazgo]:
    hallazgos: List[Hallazgo] = []
    nginx = REPO / "05_DESPLIEGUE_Y_SCRIPTS" / "nginx.conf"
    texto = leer(nginx)
    for cabecera, severidad in CABECERAS_NGINX.items():
        if re.search(r"add_header\s+" + re.escape(cabecera) + r"\b", texto, re.I):
            hallazgos.append(Hallazgo("SEC-03", "OK", f"Nginx envía {cabecera}", rel(nginx)))
        else:
            hallazgos.append(Hallazgo("SEC-03", severidad, f"Nginx no envía {cabecera}", rel(nginx),
                                      f"Agregar add_header {cabecera} ... always;"))
    if re.search(r"location\s+/actuator/", texto) and not re.search(r"(allow|deny)\s+", texto):
        hallazgos.append(Hallazgo(
            "SEC-03", "MEDIA", "Actuator expuesto públicamente a través del proxy",
            f"{rel(nginx)}: location /actuator/ sin restricción allow/deny",
            "Publicar solo /actuator/health y restringir /actuator/prometheus y /actuator/metrics a la red de monitoreo."))

    paginas = sorted((REPO / "04_FRONTEND_UI").glob("*.html"))
    faltantes = [p.name for p in paginas
                 if 'http-equiv="X-Content-Type-Options"' not in leer(p)
                 or 'http-equiv="X-Frame-Options"' not in leer(p)]
    hallazgos.append(Hallazgo(
        "SEC-03", "OK" if not faltantes else "BAJA",
        "Meta-cabeceras nosniff / DENY en vistas HTML",
        f"{len(paginas) - len(faltantes)}/{len(paginas)} vistas" + (f"; faltan en {faltantes}" if faltantes else "")))
    return hallazgos


# ---------------------------------------------------------------------------
# SEC-04 / SEC-05 Backend Spring Security
# ---------------------------------------------------------------------------
def control_backend() -> List[Hallazgo]:
    hallazgos: List[Hallazgo] = []
    base = REPO / "03_BACKEND_SPRINGBOOT" / "src" / "main" / "java" / "pe" / "gob" / "bcrp" / "sigir"
    cfg = base / "security" / "SecurityConfig.java"
    s = leer(cfg)

    rutas = ["/api/v1/entidades/**", "/api/v1/incidentes/**", "/api/v1/reportes/**"]
    protegido = re.search(r"requestMatchers\(([^)]*)\)\s*\.hasAnyRole\(", s)
    if protegido and all(r in protegido.group(1) for r in rutas):
        hallazgos.append(Hallazgo("SEC-04", "OK", "API de negocio protegida con hasAnyRole",
                                  f"{rel(cfg)}: {', '.join(rutas)}"))
    else:
        hallazgos.append(Hallazgo("SEC-04", "ALTA", "Rutas de negocio sin control de roles", rel(cfg),
                                  "Exigir hasAnyRole(...) en /api/v1/**."))
    if ".anyRequest().authenticated()" in s.replace("\n", "").replace(" ", ""):
        hallazgos.append(Hallazgo("SEC-04", "OK", "Denegación por defecto (anyRequest().authenticated())", rel(cfg)))
    if '"/api/v1/telemetria/**"' in s:
        hallazgos.append(Hallazgo("SEC-04", "BAJA", "Ruta /api/v1/telemetria/** marcada como pública",
                                  f"{rel(cfg)} (hoy no existe un controlador en esa ruta)",
                                  "Retirar el permitAll o protegerla cuando se implemente."))
    if "BCryptPasswordEncoder" in s:
        hallazgos.append(Hallazgo("SEC-05", "OK", "Contraseñas con BCrypt", rel(cfg)))
    else:
        hallazgos.append(Hallazgo("SEC-05", "ALTA", "Sin codificador BCrypt", rel(cfg)))
    if re.search(r"setAllowedOrigins\(List\.of\(\"\*\"\)\)", s):
        hallazgos.append(Hallazgo("SEC-05", "MEDIA", "CORS con origen comodín (*)", rel(cfg),
                                  "Restringir a los orígenes del frontend (p. ej. https://sigir-bcrp.local)."))
    if "ProblemDetailSecurityHandler" in s and (base / "security" / "ProblemDetailSecurityHandler.java").exists():
        hallazgos.append(Hallazgo("SEC-05", "OK", "401/403 entregados como ProblemDetail (RFC 7807)",
                                  "security/ProblemDetailSecurityHandler.java"))
    else:
        hallazgos.append(Hallazgo("SEC-05", "MEDIA", "401/403 sin cuerpo RFC 7807", rel(cfg)))

    gh = leer(base / "web" / "exception" / "GlobalExceptionHandler.java")
    if "MethodArgumentTypeMismatchException" in gh and "HttpMessageNotReadableException" in gh:
        hallazgos.append(Hallazgo("SEC-05", "OK", "Entradas mal formadas responden 400 (no 500)",
                                  "web/exception/GlobalExceptionHandler.java"))
    if re.search(r"handleGeneralException[\s\S]{0,400}ex\.getMessage\(\)", gh):
        hallazgos.append(Hallazgo("SEC-05", "BAJA", "El manejador genérico devuelve ex.getMessage() al cliente",
                                  "web/exception/GlobalExceptionHandler.java",
                                  "Devolver un mensaje genérico en 500 y registrar el detalle solo en el log."))
    return hallazgos


# ---------------------------------------------------------------------------
# SEC-06 Base de datos
# ---------------------------------------------------------------------------
def control_base_datos() -> List[Hallazgo]:
    hallazgos: List[Hallazgo] = []
    ddl = REPO / "02_BASE_DE_DATOS" / "01_SCHEMA_DDL_POSTGRESQL.sql"
    s = leer(ddl)
    if re.search(r"CREATE TRIGGER\s+trg_prohibir_mutacion_historial[\s\S]*?BEFORE\s+UPDATE\s+OR\s+DELETE", s, re.I):
        hallazgos.append(Hallazgo("SEC-06", "OK", "Trigger append-only sobre historial_estados", rel(ddl)))
    else:
        hallazgos.append(Hallazgo("SEC-06", "ALTA", "historial_estados sin trigger de inmutabilidad", rel(ddl)))
    if "ERRCODE = '55000'" in s:
        hallazgos.append(Hallazgo("SEC-06", "OK", "El trigger emite SQLSTATE 55000 (object_not_in_prerequisite_state)", rel(ddl)))
    else:
        hallazgos.append(Hallazgo("SEC-06", "BAJA", "El trigger no fija SQLSTATE (emite P0001)", rel(ddl),
                                  "Agregar USING ERRCODE = '55000' para que coincida con la documentación."))
    compose = REPO / "05_DESPLIEGUE_Y_SCRIPTS" / "docker-compose.yml"
    c = leer(compose)
    if re.search(r"[\"']127\.0\.0\.1:5432:5432[\"']", c):
        hallazgos.append(Hallazgo("SEC-06", "OK", "PostgreSQL publicado solo en loopback 127.0.0.1", rel(compose)))
    elif "5432:5432" in c:
        hallazgos.append(Hallazgo("SEC-06", "ALTA", "PostgreSQL expuesto en todas las interfaces", rel(compose)))
    return hallazgos


# ---------------------------------------------------------------------------
# SEC-07 Dependencias y build
# ---------------------------------------------------------------------------
def control_dependencias() -> List[Hallazgo]:
    hallazgos: List[Hallazgo] = []
    pom = REPO / "03_BACKEND_SPRINGBOOT" / "pom.xml"
    s = leer(pom)
    snapshots = re.findall(r"<version>([^<]*SNAPSHOT)</version>", s.split("</parent>")[-1].split("<dependencies>", 1)[-1])
    if snapshots:
        hallazgos.append(Hallazgo("SEC-07", "MEDIA", "Dependencias SNAPSHOT", ", ".join(snapshots)))
    else:
        hallazgos.append(Hallazgo("SEC-07", "OK", "Dependencias con versiones fijas (sin SNAPSHOT)", rel(pom)))
    if "jacoco-maven-plugin" in s:
        hallazgos.append(Hallazgo("SEC-07", "OK", "Cobertura controlada con JaCoCo en mvn verify", rel(pom)))
    workflow = REPO / ".github" / "workflows" / "ci-security.yml"
    w = leer(workflow)
    for herramienta, patron in (("OWASP Dependency-Check", "dependency-check"), ("CodeQL (SAST)", "codeql")):
        if patron in w.lower():
            hallazgos.append(Hallazgo("SEC-07", "OK", f"{herramienta} configurado en CI", rel(workflow)))
        else:
            hallazgos.append(Hallazgo("SEC-07", "MEDIA", f"{herramienta} ausente del pipeline", rel(workflow)))
    return hallazgos


# ---------------------------------------------------------------------------
# Modo dinámico
# ---------------------------------------------------------------------------
def control_dinamico(base_url: str) -> List[Hallazgo]:
    hallazgos: List[Hallazgo] = []
    url = base_url.rstrip("/") + "/api/v1/incidentes"
    try:
        urllib.request.urlopen(url, timeout=10)
        hallazgos.append(Hallazgo("DYN-01", "ALTA", "API responde sin credenciales", url))
        return hallazgos
    except urllib.error.HTTPError as err:
        cabeceras = {k.lower(): v for k, v in err.headers.items()}
        cuerpo = err.read().decode("utf-8", "replace")
        if err.code == 401:
            hallazgos.append(Hallazgo("DYN-01", "OK", "API rechaza peticiones sin credenciales (401)", url))
        else:
            hallazgos.append(Hallazgo("DYN-01", "ALTA", f"Respuesta inesperada sin credenciales: {err.code}", url))
        if "problem+json" in cabeceras.get("content-type", "") and '"status":401' in cuerpo.replace(" ", ""):
            hallazgos.append(Hallazgo("DYN-02", "OK", "401 con cuerpo ProblemDetail", url))
        else:
            hallazgos.append(Hallazgo("DYN-02", "MEDIA", "401 sin cuerpo ProblemDetail", url))
        for cabecera in ("x-content-type-options", "x-frame-options", "cache-control"):
            if cabecera in cabeceras:
                hallazgos.append(Hallazgo("DYN-03", "OK", f"Cabecera {cabecera}: {cabeceras[cabecera]}", url))
            else:
                hallazgos.append(Hallazgo("DYN-03", "MEDIA", f"Falta cabecera {cabecera}", url))
    except Exception as exc:  # backend no disponible
        hallazgos.append(Hallazgo("DYN-00", "INFO", "Backend no disponible para la verificación dinámica",
                                  f"{base_url}: {exc.__class__.__name__}"))
    return hallazgos


def imprimir(hallazgos: List[Hallazgo]) -> None:
    iconos = {"ALTA": "✗", "MEDIA": "!", "BAJA": "·", "INFO": "i", "OK": "✓"}
    print("=" * 96)
    print(" SIGIR - BCRP | AUDITORÍA AUTOMATIZADA DE SEGURIDAD FULLSTACK")
    print("=" * 96)
    for h in sorted(hallazgos, key=lambda x: (x.control, SEVERIDADES.index(x.severidad))):
        print(f" {iconos[h.severidad]} [{h.control}] {h.severidad:5s} {h.titulo}")
        print(f"      evidencia: {h.evidencia}")
        if h.recomendacion and h.severidad != "OK":
            print(f"      acción:    {h.recomendacion}")
    conteo = {s: sum(1 for h in hallazgos if h.severidad == s) for s in SEVERIDADES}
    print("-" * 96)
    print(" Resumen: " + " · ".join(f"{s}={n}" for s, n in conteo.items()))
    print(" Gate:    " + ("FALLA (hay hallazgos de severidad ALTA)" if conteo["ALTA"] else "APROBADO (0 hallazgos ALTA)"))


def main(argv: Optional[List[str]] = None) -> int:
    parser = argparse.ArgumentParser(description="Auditoría automatizada de seguridad SIGIR - BCRP")
    parser.add_argument("--json", help="Ruta del reporte JSON de salida")
    parser.add_argument("--base-url", help="URL del backend en ejecución para la verificación dinámica")
    args = parser.parse_args(argv)

    archivos = archivos_versionados()
    hallazgos: List[Hallazgo] = []
    hallazgos += control_secretos(archivos)
    hallazgos += control_sri(archivos)
    hallazgos += control_cabeceras()
    hallazgos += control_backend()
    hallazgos += control_base_datos()
    hallazgos += control_dependencias()
    if args.base_url:
        hallazgos += control_dinamico(args.base_url)

    imprimir(hallazgos)
    if args.json:
        Path(args.json).write_text(
            json.dumps([asdict(h) for h in hallazgos], indent=2, ensure_ascii=False), encoding="utf-8")
    return 1 if any(h.severidad == "ALTA" for h in hallazgos) else 0


if __name__ == "__main__":
    sys.exit(main())
