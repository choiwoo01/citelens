---
id: CL-ING-AIN-001
feature: ingestion
layer: adapter-in
file: backend/src/main/java/com/citelens/ingestion/adapter/in/web/SeedIngestionResponseDto.java
reqs: [FR-102, FR-501]
pattern: ResponseDtoRecord
---

# CL-ING-AIN-001 — `SeedIngestionResponseDto`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `POST /api/v1/admin/ingest/seed` 응답 직렬화 및 `IngestionSummary` 명시적 변환.
- **비책임 (Does NOT Own):** 시드 해석 및 외부 적재 실행.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- 필드: `seedCount`, `papersProcessed`, `papersUpserted`, `edgesUpserted`, `elapsedMillis`, `domainsUsed`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 불변 `ResponseDtoRecord`와 정적 `from(...)` 팩토리로 `openapi.yaml` `SeedIngestionResponse`와 1:1 매핑을 유지한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-ING-AIN-002`(`SeedIngestionController`)가 반환한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 필드 변경 시 `docs/api/openapi.yaml` `SeedIngestionResponse` 스키마를 함께 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: 수동 시드 적재 응답 DTO 최초 작성 (`FR-102`, `FR-501`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-AIN-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/adapter/in/web/SeedIngestionResponseDto.java`](../../../../backend/src/main/java/com/citelens/ingestion/adapter/in/web/SeedIngestionResponseDto.java) (`36줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `adapter-in`
- **요구사항:** `FR-102`, `FR-501`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-DOM-001`](CL-ING-DOM-001.md) — 시드 적재 배치 실행 결과 요약 불변 record (`ingestion/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AIN-002`](CL-ING-AIN-002.md) — seed-60-papers.json 또는 사용자 지정 arXiv ID 수동 적재 트리거 REST 컨트롤러 (`ingestion/adapter-in`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
