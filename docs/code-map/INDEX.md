# CiteLens 코드 맵 인덱스 (`INDEX.md`)

> 자동 생성 파일입니다. 직접 수정하지 말고 `python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --sync`를 실행하세요.

## 1. 현황 요약

| 지표 | 값 |
| --- | --- |
| 등록 컴포넌트 수 | `4` |
| 활성 Feature (Bounded Context) 수 | `4` |
| 정방향/크로스스택 의존 엣지 수 | `3` |
| 공유 DB 테이블 / REST 엔드포인트 | `6` / `0` |
| 감지된 테스트 파일 수 | `0` |

## 2. Feature / Layer별 컴포넌트 카탈로그

### Feature: `analysisjob` (1)

| ID | Layer | 패턴 | 역할 | 소스 파일 | 코드 문서 | Fan-In |
| --- | --- | --- | --- | --- | --- | --- |
| `CL-JOB-SQL-001` | `migration` | `SQL Migration` | analysis_jobs Short-Lock/Lease 상태 및 outbox_events 비동기 발행 테이블 생성 | [`V4__init_analysis_jobs_and_outbox.sql`](../../backend/src/main/resources/db/migration/V4__init_analysis_jobs_and_outbox.sql) | [문서](modules/analysisjob/CL-JOB-SQL-001.md) | `0` |

### Feature: `dependencytree` (1)

| ID | Layer | 패턴 | 역할 | 소스 파일 | 코드 문서 | Fan-In |
| --- | --- | --- | --- | --- | --- | --- |
| `CL-TRE-SQL-001` | `migration` | `SQL Migration` | citation_edges 테이블 및 양방향 커버링·LATERAL Top-M 인덱스 생성 | [`V2__init_citation_edges.sql`](../../backend/src/main/resources/db/migration/V2__init_citation_edges.sql) | [문서](modules/dependencytree/CL-TRE-SQL-001.md) | `0` |

### Feature: `lens` (1)

| ID | Layer | 패턴 | 역할 | 소스 파일 | 코드 문서 | Fan-In |
| --- | --- | --- | --- | --- | --- | --- |
| `CL-LNS-SQL-001` | `migration` | `SQL Migration` | paper_lenses 5축 저자 관점 JSONB 및 prompt_version 버전 관리 스키마 생성 | [`V3__init_paper_lenses.sql`](../../backend/src/main/resources/db/migration/V3__init_paper_lenses.sql) | [문서](modules/lens/CL-LNS-SQL-001.md) | `0` |

### Feature: `paper` (1)

| ID | Layer | 패턴 | 역할 | 소스 파일 | 코드 문서 | Fan-In |
| --- | --- | --- | --- | --- | --- | --- |
| `CL-PPR-SQL-001` | `migration` | `SQL Migration` | pg_trgm 확장 및 papers, paper_external_ids 초기 스키마와 검색·필터 인덱스 생성 | [`V1__init_extensions_and_papers.sql`](../../backend/src/main/resources/db/migration/V1__init_extensions_and_papers.sql) | [문서](modules/paper/CL-PPR-SQL-001.md) | `3` |

## 3. 요구사항(`FR`/`NFR`) 추적 매트릭스

| ID | 요구사항명 | 도입 버전 | 구현 컴포넌트 |
| --- | --- | --- | --- |
| `FR-101` | 연구자 고급 필터 검색 | `v1.0` | [`CL-PPR-SQL-001`](modules/paper/CL-PPR-SQL-001.md) |
| `FR-102` | 시드 메타데이터 정규화 적재·병합 | `v1.0` | [`CL-PPR-SQL-001`](modules/paper/CL-PPR-SQL-001.md) |
| `FR-201` | 자연어 → 구조화 필터 프리셋 변환 | `v1.1` | 미구현 (`Phase 0`) |
| `FR-202` | 고속 Dry-Run 미리보기 | `v1.1` | 미구현 (`Phase 0`) |
| `FR-203` | 과소 결과(0건) 방지 조건 자동 완화 | `v1.1` | 미구현 (`Phase 0`) |
| `FR-301` | 2단계 엣지 가중치 산정·가지치기 | `v1.1` | [`CL-TRE-SQL-001`](modules/dependencytree/CL-TRE-SQL-001.md) |
| `FR-302` | 사이클 제거·읽기 순서 트리 투영 | `v1.1` | [`CL-TRE-SQL-001`](modules/dependencytree/CL-TRE-SQL-001.md) |
| `FR-401` | 단일 논문 완결형 5축 저자 관점 추출 | `v1.0/v1.2/v2.0` | [`CL-LNS-SQL-001`](modules/lens/CL-LNS-SQL-001.md) |
| `FR-402` | 문장 ID 기반 원문 근거 검증·신뢰도 배지 | `v1.2` | [`CL-LNS-SQL-001`](modules/lens/CL-LNS-SQL-001.md) |
| `FR-501` | 외부 소스 중앙 Rate Limit·배치 병합·예산 통제 | `v1.1` | 미구현 (`Phase 0`) |
| `FR-502` | 중복 분석 방지(Short-Lock+Lease)·비동기 상태 관리 | `v1.1~v1.2` | [`CL-JOB-SQL-001`](modules/analysisjob/CL-JOB-SQL-001.md) |
| `NFR-01` | 응답 지연 (필터/Dry-Run p95 200ms / E2E 2.5s) | `v1.1` | [`CL-PPR-SQL-001`](modules/paper/CL-PPR-SQL-001.md) |
| `NFR-02` | 응답 지연 (3홉 트리 p95 500ms / 캐시 50ms) | `v1.1` | [`CL-TRE-SQL-001`](modules/dependencytree/CL-TRE-SQL-001.md) |
| `NFR-03` | 비용·호출 안전성 (429 0건, 일 \$0.95 하드캡) | `v1.1` | [`CL-JOB-SQL-001`](modules/analysisjob/CL-JOB-SQL-001.md) |
| `NFR-04` | 정합성·환각 방어 (0건율 0%, 검증률 100%) | `v1.1~v1.2` | [`CL-LNS-SQL-001`](modules/lens/CL-LNS-SQL-001.md) |
| `NFR-05` | 장애 격리·가용성 (20% 장애 시 99%+) | `v1.2` | [`CL-JOB-SQL-001`](modules/analysisjob/CL-JOB-SQL-001.md) |
| `NFR-06` | 관측성·진화 추적 (메트릭 + ADR + 거버넌스) | `Phase 0~v2.0` | 미구현 (`Phase 0`) |
| `NFR-07` | 저작권 컴플라이언스 (OA 전용·단문 스니펫) | `v1.0~v1.2` | [`CL-LNS-SQL-001`](modules/lens/CL-LNS-SQL-001.md), [`CL-PPR-SQL-001`](modules/paper/CL-PPR-SQL-001.md) |
