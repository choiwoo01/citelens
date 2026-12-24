# ADR-006: 화이트리스트 Filter AST 검증 및 Dry-Run 정밀도 vs 지연 트레이드오프

- **상태:** Accepted
- **작성일:** 2026-12-23
- **적용 버전:** v1.1
- **관련 요구사항:** `FR-201`, `FR-202`, `FR-203`, `NFR-01`, `NFR-04`, `NFR-05`

---

## 1. 배경 및 문제 상황 (Context)
- 필터 프리셋 빌더의 **Dry-Run 미리보기**는 저장 전 사용자가 조합하거나 LLM이 추천한 다중 조건(연도·학회 등급·카테고리·키워드·코드 공개 여부)에 대해 예상 결과 수, 연도별 분포, 대표 논문 2편을 **`p95 200ms` 이내**에 병렬 반환해야 한다.
- 하지만 자유 문자열 조건을 그대로 SQL에 반영하면 SQL 인젝션과 과도한 `OR`/`IN` 조건 폭발 위험이 생기고, 매 요청마다 정밀 `COUNT(*)` 전체 스캔·`GROUP BY`를 수행하면 데이터 증가 시 DB CPU와 지연시간이 급격히 치솟는다.

## 2. 검토한 대안 (Considered Options)
1. **대안 A (채택): 화이트리스트 Filter AST(깊이·분기 상한) + `SET LOCAL statement_timeout` + 정규화 해시 Redis 캐시 + 상한(`LIMIT 1001`)/통계 근사 집계 전환**
   - 모든 조건을 `sealed interface FilterAstNode`와 바인딩 파라미터로 변환해 인젝션을 차단하고, 소규모 결과만 정밀 집계하며 대량 결과는 `"1000+"` 상한 또는 통계 근사치(`reltuples`)로 빠르게 응답한다.
2. **대안 B (기각): 매 Dry-Run 요청마다 정밀 `COUNT(*)` + 전체 `GROUP BY published_year` 수행**
   - 수십만 행 규모에서 매 프리셋 3개 병렬 집계 시 Sequential/Bitmap Scan 부담이 폭증해 `p95 200ms` SLO와 DB 보호를 동시에 만족할 수 없음.
3. **대안 C (기각): LLM이 생성한 SQL `WHERE` 절을 직접 실행**
   - 치명적인 SQL 인젝션·성능 폭발(Cross Join, 풀스캔) 취약점이 발생하므로 전면 금지함.

## 3. 결정 사항 및 근거 (Decision)
- **안전 파싱:** 사용자·LLM 조건은 허용 필드/Enum/카테고리 화이트리스트 기반 **Filter AST**로 검증(최대 깊이 3, `OR`/`IN` 최대 분기 수 상한) 후 파라미터화된 SQL로만 컴파일한다.
- **DB 보호 및 캐시:** Dry-Run 트랜잭션에 **`SET LOCAL statement_timeout = '500ms'`**를 강제하고, 정규화된 AST의 SHA-256 해시를 Redis 캐시 키로 삼아 동일 조건 재계산을 제거한다(스탬피드 방어 포함).
- **정밀도 vs 지연 트레이드오프:** 정확히 2편 미만 판별(`FR-203` 자동 완화 트리거)이 필수이므로 소규모 범위에서는 정밀 `LIMIT 1001` 카운트를 유지하고, 대량·타임아웃 임박 시 통계 근사치로 우아하게 전환해 사용자 응답에 `countMode: EXACT | CAPPED | APPROXIMATE`를 투명하게 표기한다.
- `EXP-02`에서 매 요청 정밀 `COUNT(*)` 대비 `p95` 지연, DB CPU 점유율, 캐시 히트율을 실측한다.

## 4. 결과 및 트레이드오프 (Consequences & Trade-offs)
- **기대 효과 (Pros):**
  - SQL 인젝션·`OR` 조건 폭발 원천 차단 및 DB 전체 장애 전이 방지
  - 프리셋 미리보기 `p95 200ms` 이내 및 캐시 히트 시 초저지연 응답 달성
  - *"사용자 경험(정확도)과 DB 보호(지연·CPU) 간 트레이드오프"*를 명확한 수치로 증명
- **감수하는 한계/비용 (Cons & Risks):**
  - 1,000건 초과 결과에서는 정확한 1의 자리 건수 대신 `"1000+"` 또는 근사치가 표시될 수 있음
  - 연도별 분포 히스토그램은 캐시 TTL 구간 동안 미세한 지연 반영(Eventual Consistency)을 허용함

## 5. 향후 전환 트리거 (Evolution Threshold)
- 근사 건수 오차가 핵심 UX 결함으로 확인되거나, **50만 편 이상 복합 패싯 집계**에서 인덱스·캐시 튜닝 후에도 **`p95 > 200ms`**가 지속될 때 PostgreSQL Materialized View 또는 OpenSearch 집계를 분리 검토한다.

## 6. 500K `EXP-08` 실측 보정 (`2026-12-24`)
- 실제 `500,000`편 코퍼스에서 실시간 패싯 `GROUP BY`가 **`199.179 ms`**(`shared hit=25,071 read=133,834`)로 본 문서의 `200ms` 임계선에 정확히 도달함.
- `V8`에서 `mv_paper_facet_stats` (`CONCURRENTLY` 리프레시 `392.8 ms`, 조회 **`0.131 ms` = `1,520×`**) 및 Advisory Lock 관리 API(`POST /api/v1/admin/views/refresh`)를 도입해 OpenSearch 분리 없이 임계점을 해소함([`EXP-08` 리포트](../benchmarks/2026-12-24-04-exp08-500k-scaleup-halfvec-mv.md), [`ADR-010`](010-pgvector-halfvec-iterative-scan-and-mv-thresholds.md)).
