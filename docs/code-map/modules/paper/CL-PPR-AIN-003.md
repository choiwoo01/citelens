---
id: CL-PPR-AIN-003
feature: paper
layer: adapter-in
file: backend/src/main/java/com/citelens/paper/adapter/in/web/PaperEmbeddingAdminController.java
reqs: [FR-101, NFR-03]
pattern: RestController
---

# CL-PPR-AIN-003 — PaperEmbeddingAdminController

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `POST /api/v1/admin/embeddings/backfill` 수동 백필 엔드포인트를 제공하고 `MANUAL_INGESTION_ENABLED` 보안 토글을 확인한다.
- **비책임 (Does NOT Own):** 벡터 생성·저장 로직과 `limit` 범위 도메인 검증은 `BackfillPaperEmbeddingsHandler`에 위임한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 엔드포인트:** `POST /api/v1/admin/embeddings/backfill` (선택 JSON `{ "limit": 50 }`)
- **실패 / 예외 정책:** `MANUAL_INGESTION_ENABLED=false`이면 RFC 7807 `403 FORBIDDEN`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** Thin REST Controller
- **선택 이유:** `SeedIngestionController`와 동일한 보안 가드 패턴(`manualTriggerEnabled`)을 재사용해 운영(Cloud Run) 환경에서 외부 크레딧 오남용을 차단한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `BackfillPaperEmbeddingsUseCase`(`CL-PPR-PIN-002`) 및 `CiteLensRuntimeProperties`(`CL-SHR-CFG-003`)에 의존한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `@Transactional` 선언 금지. `openapi.yaml` 스키마와 응답 `record` 필드를 1:1 유지한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: 최초 작성 (`POST /api/v1/admin/embeddings/backfill`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-AIN-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/adapter/in/web/PaperEmbeddingAdminController.java`](../../../../backend/src/main/java/com/citelens/paper/adapter/in/web/PaperEmbeddingAdminController.java) (`51줄`, `java`)
- **Bounded Context / Layer:** `paper` / `adapter-in`
- **요구사항:** `FR-101`, `NFR-03`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-PIN-002`](CL-PPR-PIN-002.md) — 미생성 논문 pgvector 임베딩 배치 백필 유스케이스 인바운드 포트 (`paper/port-in`, `code_import`)
- [`CL-SHR-CFG-003`](../shared/CL-SHR-CFG-003.md) — Gemini, 프롬프트 버전, Dry-Run, 학술 API, GROBID, 비동기 작업 설정 불변 record (`shared/config`, `code_import`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
