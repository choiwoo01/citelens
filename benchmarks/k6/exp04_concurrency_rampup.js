import http from 'k6/http';
import { check, sleep } from 'k6';

// EXP-04: Concurrency Ramp-up + Spike test (HikariCP pool & Virtual Threads Before vs After)
// Run via: docker compose --profile loadtest run --rm -e BASE_URL=http://api:8080 k6 run /scripts/exp04_concurrency_rampup.js
const BASE_URL = __ENV.BASE_URL || 'http://api:8080';

export const options = {
  stages: [
    { duration: '10s', target: 15 },
    { duration: '15s', target: 30 },
    { duration: '15s', target: 60 }, // Spike
    { duration: '5s', target: 0 },
  ],
  thresholds: {
    http_req_failed: ['rate<0.05'],
  },
};

export default function () {
  const roll = Math.random();
  let res;
  if (roll < 0.5) {
    res = http.get(`${BASE_URL}/api/v1/papers?query=retrieval&domainProfile=CS_AI&sortBy=FWCI&limit=20`);
    check(res, { 'search 200': (r) => r.status === 200 });
  } else if (roll < 0.8) {
    res = http.get(`${BASE_URL}/api/v1/papers/1/dependency-tree?hops=3&maxNodes=30`);
    check(res, { 'tree 200': (r) => r.status === 200 });
  } else {
    const body = JSON.stringify({
      question: 'retrieval augmented generation efficiency',
      domainProfile: 'CS_AI',
      peerReviewedOnly: true,
    });
    res = http.post(`${BASE_URL}/api/v1/filter-assist/preview`, body, {
      headers: { 'Content-Type': 'application/json' },
    });
    check(res, { 'dryrun 200': (r) => r.status === 200 });
  }
  sleep(0.05);
}
