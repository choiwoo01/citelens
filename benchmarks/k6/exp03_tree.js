import http from 'k6/http';
import { check, sleep } from 'k6';

// EXP-03: 3-hop citation dependency tree with WITH RECURSIVE ... CYCLE + LATERAL + Redis cache
const BASE_URL = __ENV.BASE_URL || 'http://host.docker.internal:8080';

export const options = {
  stages: [
    { duration: '10s', target: 10 },
    { duration: '20s', target: 30 },
    { duration: '10s', target: 0 },
  ],
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<500'],
  },
};

export default function () {
  const res = http.get(`${BASE_URL}/api/v1/papers/1/dependency-tree?hops=3&maxNodes=30`);
  check(res, {
    'status is 200': (r) => r.status === 200,
    'has nodes': (r) => Array.isArray(r.json('nodes')) && r.json('nodes').length > 0,
  });
  sleep(0.1);
}
