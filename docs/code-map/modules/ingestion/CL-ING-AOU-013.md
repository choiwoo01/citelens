---
id: CL-ING-AOU-013
feature: ingestion
layer: adapter-out
file: backend/src/main/java/com/citelens/ingestion/adapter/out/external/SemanticScholarCitationContextAdapter.java
reqs: [FR-303, FR-501, NFR-03, NFR-05]
pattern: AntiCorruptionAdapter
---

# CL-ING-AOU-013 — SemanticScholarCitationContextAdapter

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** S2 `/graph/v1/paper/{id}/references` 및 `/citations`에서 `contexts`, `intents`, `isInfluential`을 중앙 Lua Rate Limit(1 RPS)·`Bulkhead(1)`·`CircuitBreaker` 보호 하에 조회한다.
- **비책임 (Does NOT Own):** DB 갱신 및 입장 분류.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `S2_API_KEY` 미설정·비활성 시 빈 목록(`partialFailure=false`)으로 스킵하며, `429`/`5xx`/파싱 오류 시 `FetchOutcome(items, partialFailure=true)`로 부분 실패를 명시 반환한다. `rateLimiter.acquireBlocking`은 공유 `Bulkhead`/`CircuitBreaker` 바깥에서 실행한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `SemanticScholarEnrichmentAdapter`(185줄) 비대화를 방지하기 위해 `M-08` 설계에 따라 별도 어댑터로 분리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `ExternalRateLimiterPort`(`"s2"`)와 공유 `academicRestClient`를 사용한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `x-api-key` 헤더를 로그에 절대 출력하지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-303`, `FR-501`, `NFR-03`, `NFR-05`)
- `2026-12-28`: CP1 감사 수정 (`F-05`, `F-21`) — 공유 S2 CB/Bulkhead 주입, Rate Limit 외부 분리, `FetchOutcome.partialFailure` 반환

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-AOU-013`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/adapter/out/external/SemanticScholarCitationContextAdapter.java`](../../../../backend/src/main/java/com/citelens/ingestion/adapter/out/external/SemanticScholarCitationContextAdapter.java) (`160줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `adapter-out`
- **요구사항:** `FR-303`, `FR-501`, `NFR-03`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-POU-004`](CL-ING-POU-004.md) — 외부 학술 API 중앙 토큰 버킷 Rate Limiter 포트 (`ingestion/port-out`, `code_import`)
- [`CL-ING-POU-006`](CL-ING-POU-006.md) — 외부 학술 API(Semantic Scholar) 인용·참조 문맥 조회 반부패 포트(부분 실패 신호 포함) (`ingestion/port-out`, `code_import`)
- [`CL-SHR-CFG-003`](../shared/CL-SHR-CFG-003.md) — Gemini, 프롬프트 버전, Dry-Run, 학술 API, GROBID, 비동기 작업 설정 불변 record (`shared/config`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
