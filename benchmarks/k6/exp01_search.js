import http from 'k6/http';
import { check, sleep } from 'k6';

// EXP-01: Composite filter search baseline vs GIN(pg_trgm/tsvector) + Keyset paging
const BASE_URL = __ENV.BASE_URL || 'http://host.docker.internal:8080';

export const options = {
  stages: [
    { duration: '15s', target: 10 },
    { duration: '30s', target: 30 },
    { duration: '15s', target: 0 },
  ],
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<200'],
  },
};

export default function () {
  const url = `${BASE_URL}/api/v1/papers?query=retrieval&venueTiers=TOP_CONF&yearFrom=2020&sortBy=CITATION_ACCELERATION&limit=20`;
  const res = http.get(url);
  check(res, {
    'status is 200': (r) => r.status === 200,
    'has items array': (r) => Array.isArray(r.json('items')),
  });
  sleep(0.2);
}
