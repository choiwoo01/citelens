# ADR-004: Short-Lock + DB Lease, 예산 하드캡 및 캐시 스탬피드 방어

- **상태:** Accepted
- **작성일:** 2026-12-23
- **적용 버전:** v1.1 ~ v1.2
- **관련 요구사항:** `FR-201`, `FR-202`, `FR-501`, `FR-502`, `NFR-01`, `NFR-03`, `NFR-05`

---

## 1. 배경 및 문제 상황 (Context)
- 동일 논문에 대한 동시 분석 요청 100건이나 Redis 캐시 만료 시점의 동시 트래픽 스파이크(Cache Stampede)가 몰리면 **중복 LLM 과금, 외부 API `429` 에러 폭증, DB 커넥션 풀 고갈**이 발생한다.
- 특히 10~25초가 걸리는 LLM/GROBID 호출 구간 전체를 Redis 분산 락으로 감싸는 방식은 TTL 만료·워커 정지 시 이중 실행을 막지 못한다.

## 2. 검토한 대안 (Considered Options)
1. **대안 A (채택): DB Unique + 짧은 Redis 선점(Short-Lock) + DB Lease(`locked_until`) + Redis Lua Rate Limit/예산 가드 + 캐시 스탬피드 방어**
   - `UNIQUE (paper_id, target_mode, schema_version, prompt_version)`으로 단 1건의 작업 레코드만 허용하고, 워커가 상태 선점 시점에만 짧은 원자 연산으로 `locked_until = NOW() + 90s` Lease를 기록한 뒤 외부 I/O를 수행한다.
2. **대안 B (기각): 장시간 외부 I/O 구간 전체에 분산 락 유지**
   - GC Pause나 네트워크 지연으로 락 TTL이 만료되면 두 워커가 동시에 LLM을 호출해 중복 과금이 발생하며, 락 해제 오류 시 작업이 영구 교착됨.
3. **대안 C (기각): JVM 로컬 `synchronized` / `RateLimiter`에만 의존**
   - Cloud Run 등 다중 인스턴스 확장 시 인스턴스 수만큼 Rate Limit과 예산이 배수로 초과됨.

## 3. 결정 사항 및 근거 (Decision)
- **중복 분석 방지:** DB Unique 제약 + `locked_until` Lease로 동시 100스레드 경합에서도 중복 LLM 호출 **0건** 및 워커 크래시 후 자동 복구성을 동시에 확보한다.
- **비용·Rate Limit 중앙 제어:** Redis Lua Token Bucket(S2 `1 token / 1,050ms`, arXiv `1 token / 3,100ms` + `Bulkhead(1)`)과 OpenAlex 일 누적 키(WARN **\$0.80**, 하드캡 **\$0.95** 즉시 차단)를 운영한다.
- **캐시 스탬피드 방어:** 정규화 필터 해시·서브그래프 Redis 캐시 미스 시 짧은 분산 Mutex(Single-Flight) 또는 Stale-While-Revalidate + TTL 지터를 적용하고, Redis 장애(`300ms` 타임아웃) 시 조회는 DB Bypass·수집은 보수적 로컬 제한으로 강등한다.

## 4. 결과 및 트레이드오프 (Consequences & Trade-offs)
- **기대 효과 (Pros):**
  - 외부 API `429` **0건**, 일일 예산 **\$0.95 초과 0건**, 동일 버전 중복 LLM 호출 **0건** 달성
  - 캐시 만료 시 DB CPU 스파이크 억제 및 Redis 일시 장애 시 무중단 강등
- **감수하는 한계/비용 (Cons & Risks):**
  - `locked_until` 만료 직전 느린 워커가 결과를 뒤늦게 쓸 때를 대비한 fencing 조건(`WHERE status='PROCESSING' AND locked_until > NOW()` 또는 작업 토큰 확인)이 추가로 필요함
  - Redis 가용성에 따라 일부 글로벌 제어 정밀도가 일시적으로 보수적 로컬 모드로 낮아짐

## 5. 향후 전환 트리거 (Evolution Threshold)
- **다중 리전/샤딩 분리** 또는 월 LLM 비용 임계점(예: 테스트 예산 확대 기준) 초과 시 중앙 분산 작업 조정기 및 유사 질의 임베딩 기반 시맨틱 캐시 도입을 검토한다.
