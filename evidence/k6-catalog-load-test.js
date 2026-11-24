import http from 'k6/http';
import { check, sleep } from 'k6';

// Навчальний навантажувальний сценарій каталогу (п. Д.5.6 методичних вказівок)
// Запуск: k6 run evidence/k6-catalog-load-test.js
export const options = {
  stages: [
    { duration: '30s', target: 5 },   // прогрівання
    { duration: '1m', target: 10 },   // сталий режим (10 VU)
    { duration: '30s', target: 25 },  // пікове навантаження (25 VU)
    { duration: '20s', target: 0 },   // завершення
  ],
  thresholds: {
    http_req_duration: ['p(95)<800'],
    http_req_failed: ['rate<0.01'],
  },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

export default function () {
  const homeRes = http.get(`${BASE_URL}/`);
  check(homeRes, {
    'GET / status 200': (r) => r.status === 200,
  });

  const catalogRes = http.get(`${BASE_URL}/catalog?category=gpu&inStockOnly=true&sort=price_asc`);
  check(catalogRes, {
    'GET /catalog status 200': (r) => r.status === 200,
  });

  sleep(1);
}
