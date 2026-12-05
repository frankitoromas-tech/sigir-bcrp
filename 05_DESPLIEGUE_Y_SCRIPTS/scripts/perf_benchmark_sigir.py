#!/usr/bin/env python3
"""
SIGIR - BCRP | Performance & SLA Benchmark Tool (Observabilidad / Monitoreo)
Mide latencia p50 / p95 / p99, throughput (req/s) y tasa de errores sobre endpoints reales
(Health Actuator, Prometheus Metrics y API REST BCRP).
Uso:
  python3 05_DESPLIEGUE_Y_SCRIPTS/scripts/perf_benchmark_sigir.py --base-url http://127.0.0.1:8080 --requests 60 --concurrency 8
"""

import argparse
import base64
import json
import math
import statistics
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor, as_completed


def percentile(sorted_vals, pct):
    if not sorted_vals:
        return 0.0
    k = (len(sorted_vals) - 1) * (pct / 100.0)
    f = math.floor(k)
    c = math.ceil(k)
    if f == c:
        return sorted_vals[int(k)]
    return sorted_vals[f] + (sorted_vals[c] - sorted_vals[f]) * (k - f)


def hit_endpoint(url, headers=None, timeout=5.0):
    req = urllib.request.Request(url, headers=headers or {}, method="GET")
    start = time.perf_counter()
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            resp.read()
            elapsed_ms = (time.perf_counter() - start) * 1000.0
            corr_id = resp.headers.get("X-Correlation-Id", "")
            return resp.status, elapsed_ms, bool(corr_id), None
    except urllib.error.HTTPError as err:
        elapsed_ms = (time.perf_counter() - start) * 1000.0
        return err.code, elapsed_ms, False, f"HTTP {err.code}"
    except Exception as ex:
        elapsed_ms = (time.perf_counter() - start) * 1000.0
        return 0, elapsed_ms, False, str(ex)


def run_benchmark(base_url, total_requests, concurrency, warmup_requests=8):
    auth_token = base64.b64encode(b"supervisor.bcrp:Bcrp2026!").decode("ascii")
    targets = [
        ("/actuator/health", {}),
        ("/actuator/prometheus", {}),
        ("/api/v1/entidades", {"Authorization": f"Basic {auth_token}"}),
        ("/api/v1/incidentes/activos", {"Authorization": f"Basic {auth_token}"}),
    ]

    # Calentamiento JVM JIT previo a la medición
    for w in range(warmup_requests):
        path, hdrs = targets[w % len(targets)]
        hit_endpoint(f"{base_url.rstrip('/')}{path}", hdrs)

    latencies = []
    errors = 0
    corr_hits = 0
    status_counts = {}

    t_start = time.perf_counter()
    with ThreadPoolExecutor(max_workers=concurrency) as pool:
        futures = []
        for idx in range(total_requests):
            path, hdrs = targets[idx % len(targets)]
            futures.append(pool.submit(hit_endpoint, f"{base_url.rstrip('/')}{path}", hdrs))

        for fut in as_completed(futures):
            code, ms, has_corr, err = fut.result()
            latencies.append(ms)
            status_counts[str(code)] = status_counts.get(str(code), 0) + 1
            if has_corr:
                corr_hits += 1
            if code != 200 or err:
                errors += 1

    wall_sec = max(time.perf_counter() - t_start, 0.001)
    latencies.sort()

    summary = {
        "base_url": base_url,
        "warmup_requests": warmup_requests,
        "total_requests": total_requests,
        "concurrency": concurrency,
        "duration_sec": round(wall_sec, 3),
        "throughput_rps": round(total_requests / wall_sec, 2),
        "error_count": errors,
        "error_rate_pct": round((errors / total_requests) * 100.0, 2),
        "correlation_header_pct": round((corr_hits / total_requests) * 100.0, 2),
        "latency_ms": {
            "min": round(min(latencies), 2) if latencies else 0.0,
            "avg": round(statistics.mean(latencies), 2) if latencies else 0.0,
            "p50": round(percentile(latencies, 50), 2),
            "p95": round(percentile(latencies, 95), 2),
            "p99": round(percentile(latencies, 99), 2),
            "max": round(max(latencies), 2) if latencies else 0.0,
        },
        "http_statuses": status_counts,
        "sla_p95_under_250ms": percentile(latencies, 95) < 250.0,
    }
    return summary


def main():
    parser = argparse.ArgumentParser(description="Benchmark de rendimiento HTTP SIGIR - BCRP")
    parser.add_argument("--base-url", default="http://127.0.0.1:8080")
    parser.add_argument("--requests", type=int, default=60)
    parser.add_argument("--concurrency", type=int, default=8)
    parser.add_argument("--warmup", type=int, default=8)
    args = parser.parse_args()

    res = run_benchmark(args.base_url, args.requests, args.concurrency, args.warmup)
    print(json.dumps(res, indent=2, ensure_ascii=False))
    if res["error_count"] > 0 or not res["sla_p95_under_250ms"]:
        raise SystemExit(1)


if __name__ == "__main__":
    main()
