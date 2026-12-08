import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE_URL = __ENV.BASE_URL;

export const options = {
  stages: [
    { duration: '2m', target: 200 },
    { duration: '3m', target: 500 },
    { duration: '3m', target: 1000 },
    { duration: '3m', target: 2000 },
    { duration: '3m', target: 2000 },
    { duration: '1m', target: 0 },
  ],
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<800'],
  },
};

export default function () {
  const pagina = http.get(`${BASE_URL}/`);
  check(pagina, { 'pagina responde 200': (r) => r.status === 200 });

  const convocatorias = http.get(`${BASE_URL}/api/public/convocatorias`);
  check(convocatorias, { 'convocatorias responde 200': (r) => r.status === 200 });

  const sectores = http.get(`${BASE_URL}/api/public/sectores-mineros`);
  check(sectores, { 'sectores responde 200': (r) => r.status === 200 });

  sleep(1);
}
