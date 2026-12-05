import http from 'k6/http';
import { check, sleep } from 'k6';
import encoding from 'k6/encoding';

export const options = {
  stages: [
    { duration: '10s', target: 10 },
    { duration: '20s', target: 25 },
    { duration: '10s', target: 0 },
  ],
  thresholds: {
    http_req_duration: ['p(95)<250'],
    http_req_failed: ['rate<0.01'],
  },
};

const BASE_URL = __ENV.SIGIR_BASE_URL || 'http://localhost:8080';
const AUTH_HEADER = 'Basic ' + encoding.b64encode('supervisor.bcrp:Bcrp2026!');

export default function () {
  const healthRes = http.get(`${BASE_URL}/actuator/health`);
  check(healthRes, {
    'health HTTP 200': (r) => r.status === 200,
    'correlation header presente': (r) => Boolean(r.headers['X-Correlation-Id']),
  });

  const entidadesRes = http.get(`${BASE_URL}/api/v1/entidades`, {
    headers: { Authorization: AUTH_HEADER },
  });
  check(entidadesRes, {
    'entidades HTTP 200': (r) => r.status === 200,
  });

  sleep(0.5);
}
