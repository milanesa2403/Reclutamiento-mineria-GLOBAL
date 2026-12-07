import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE_URL = __ENV.BASE_URL;

export const options = {
  stages: [
    { duration: '30s', target: 10 },
    { duration: '1m', target: 30 },
    { duration: '30s', target: 0 },
  ],
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<800'],
  },
};

export default function () {
  const pagina = http.get(`${BASE_URL}/`);
  check(pagina, { 'pagina responde 200': (r) => r.status === 200 });

  if (__ITER % 20 === 0) {
    const salud = http.get(`${BASE_URL}/api/health`);
    check(salud, { 'api responde 200': (r) => r.status === 200 });
  }

  sleep(1);
}
