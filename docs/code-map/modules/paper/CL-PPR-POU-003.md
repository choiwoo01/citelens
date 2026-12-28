---
id: CL-PPR-POU-003
feature: paper
layer: port-out
file: backend/src/main/java/com/citelens/paper/application/port/out/PaperVectorSearchPort.java
reqs: [FR-101, NFR-01]
pattern: OutboundPort
---

# CL-PPR-POU-003 — `PaperVectorSearchPort`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `pgvector` 코사인 거리 기반 Top-K 후보 검색 및 논문 임베딩 저장 계약.
- **비책임 (Does NOT Own):** 임베딩 생성 및 RRF 순위 융합.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `searchByVector`: `criteria`의 동료심사/메타데이터 필터와 `embedding IS NOT NULL` 조건을 모두 유지해 `Partial HNSW` 인덱스와 일치시킨다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- CQRS 벡터 읽기 포트를 어휘 검색 포트(`CL-PPR-POU-001`)와 분리해 변경 폭발 반경을 축소한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-PPR-AOU-003`(`JdbcPaperVectorSearchAdapter`)이 구현하고 `CL-PPR-APP-001`(`SearchPapersQueryHandler`)이 호출한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `topK`는 RRF 융합 품질을 위해 호출 limit 이상(기본 `max(limit*3, 50)`)으로 요청한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: `Stage D (v2.0)` 벡터 검색 아웃바운드 포트 최초 작성 (`FR-101`, `EXP-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-POU-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/application/port/out/PaperVectorSearchPort.java`](../../../../backend/src/main/java/com/citelens/paper/application/port/out/PaperVectorSearchPort.java) (`32줄`, `java`)
- **Bounded Context / Layer:** `paper` / `port-out`
- **요구사항:** `FR-101`, `NFR-01`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-009`](CL-PPR-DOM-009.md) — 논문 고급 필터·분야 프로파일·동료심사 신뢰 조건 불변 record (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-010`](CL-PPR-DOM-010.md) — 논문 검색 결과 요약 읽기 모델 불변 record (동료심사·FWCI·Topics 포함) (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-019`](CL-PPR-DOM-019.md) — 768차원 L2 정규화 임베딩 벡터 불변 값 객체 및 pgvector 리터럴 변환기 (`paper/domain`, `code_import`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-PPR-AOU-003`](CL-PPR-AOU-003.md) — pgvector Partial HNSW 코사인 거리 기반 Top-K 검색 및 임베딩 저장 어댑터 (`paper/adapter-out`)
- [`CL-PPR-APP-001`](CL-PPR-APP-001.md) — 어휘 Keyset 검색·pgvector+RRF 하이브리드 검색·장애 폴백 유스케이스 핸들러 (`paper/application`)
- [`CL-PPR-APP-002`](CL-PPR-APP-002.md) — 트랜잭션 외부에서 Gemini Embedding 2로 미생성 논문 벡터를 백필·저장하는 핸들러 (`paper/application`)
- [`CL-PPR-APP-004`](CL-PPR-APP-004.md) — 트랜잭션 외부에서 단일 논문 pgvector 임베딩을 생성·저장하는 핸들러 (`paper/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
