# [Benchmark / Test Report] YYYY-MM-DD-NN EXP-XX 측정 주제

- **측정일:** YYYY-MM-DD
- **실험 ID / 대상 버전:** `EXP-XX` | v1.0 | v1.1 | v1.2 | v2.0
- **검증 대상 SLO:** `NFR-xx` (목표 수치 명시)
- **데이터셋 규모 / 시드 버전:** (예: Snowball 시드 논문 N편, 인용 간선 M개, `benchmarks/seed/...`)

---

## 1. 실행 환경 및 컨테이너 · JVM 리소스 스펙
| 항목 | 설정 값 | 비고 |
| --- | --- | --- |
| 호스트 환경 (OS / RAM / Swap) | (예: WSL2 Ubuntu / `free -h` 측정값) | 측정 전후 Swap `0` 확인 |
| Docker Compose `profile` | `app` (단독) / `loadtest` 분리 | 메모리 경합 차단 |
| API 컨테이너 (`cpus` / `memory` / JVM `-Xmx`) | (예: `2` / `1g` / `-Xmx640m`) | |
| PostgreSQL 16 (`cpus` / `memory` / `shared_buffers`) | (예: `2` / `1.5g` / `384MB`) | |
| Redis 7 (`cpus` / `memory` / `maxmemory`) | (예: `0.5` / `256m` / `192mb`) | |

## 2. 실험 가설 및 재현 명령어
- **가설 (Hypothesis):** (예: `ILIKE` 순차 스캔을 `GIN(pg_trgm)` + Keyset 페이징으로 교체하면 `Shared Read`가 급감하고 `p95`가 200ms 이하로 하락한다.)
```bash
# 재현 가능한 테스트/벤치마크 실행 명령어 (워밍업 포함)
```

## 3. 전후 요약 지표 (Before → After)
| 지표 | 목표 (SLO) | Baseline (Before) | Optimized (After) | 변화율 |
| --- | --- | --- | --- | --- |
| `p50` / `p95` / `p99` (ms) | | | | |
| TPS / 에러율(`429`, `5xx`, %) | | | | |
| 요청당 SQL 수 / Payload (KB) | | | | |
| 캐시 히트율(%) / 추정 토큰 비용 | | | | |

## 4. `EXPLAIN (ANALYZE, BUFFERS)` 핵심 비교 발췌
```text
-- [Before] Plan node, Buffers (shared hit=... read=...), Execution Time: ... ms

-- [After] Plan node, Buffers (shared hit=... read=...), Execution Time: ... ms
```

## 5. 상세 실행 결과 원문 (k6 / WireMock / Test Output)
```text
(여기에 k6 요약 리포트, WireMock 장애 주입 로그, 또는 Testcontainers 통합 테스트 로그 원문을 기록)
```

## 6. 가설 검증 결론 · 실패/재조정 이력 · 후속 ADR 연결
- 측정 수치가 가설과 일치/불일치한 원인 해석, 실패했던 튜닝 시도, 전환 임계점 도달 여부
