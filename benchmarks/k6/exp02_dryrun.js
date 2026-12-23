import http from 'k6/http';
import { check, sleep } from 'k6';

// EXP-02: Filter preset Dry-Run preview with Redis normalized hash cache & LIMIT 1001
const BASE_URL = __ENV.BASE_URL || 'http://host.docker.internal:8080';

export const options = {
  stages: [
    { duration: '10s', target: 10 },
    { duration: '20s', target: 25 },
    { duration: '10s', target: 0 },
  ],
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<200'],
  },
};

export default function () {
  const payload = JSON.stringify({
    question: 'retrieval augmented generation efficiency',
    domainProfile: 'CS_AI',
    peerReviewedOnly: true,
  });
  const res = http.post(`${BASE_URL}/api/v1/filter-assist/preview`, payload, {
    headers: { 'Content-Type': 'application/json' },
  });
  check(res, {
    'status is 200': (r) => r.status === 200,
    'has 3 presets': (r) => Array.isArray(r.json('presets')) && r.json('presets').length === 3,
  });
  sleep(0.2);
}
