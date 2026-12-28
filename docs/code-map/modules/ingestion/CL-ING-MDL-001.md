---
id: CL-ING-MDL-001
feature: ingestion
layer: model
file: frontend/src/features/ingestion/model/ingestionTypes.ts
reqs: [FR-103, NFR-09]
pattern: Model
---

# CL-ING-MDL-001 — 실시간 논문 Import 요청·응답 타입 정의

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `POST /api/v1/papers/import` 요청(`PaperImportRequest`)과 응답(`PaperImportResponse`, `ImportIdentifierType`)의 불변 TypeScript 타입을 OpenAPI 및 백엔드 `PaperImportResponseDto`와 1:1로 정의한다.
- **비책임 (Does NOT Own):** HTTP 호출, 입력 검증, React 상태 관리, UI 렌더링은 각각 `api/`, `hooks/`, `components/` 계층에 위임한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `ImportIdentifierType` (`'DOI' | 'ARXIV' | 'OPENALEX'`), `PaperImportRequest`, `PaperImportResponse`.
- **불변식 (Invariants):** 모든 필드는 `readonly`이며 `any`를 사용하지 않는다. `venueTier`, `domainProfile`, `documentType`, `reviewStatus`는 `CL-PPR-MDL-001`의 도메인 리터럴 유니온을 재사용한다.
- **실패 / 예외 정책:** 순수 타입 모듈로 런타임 예외를 발생시키지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** Model (불변 DTO Contract)
- **선택 이유:** `paper` 도메인 열거 타입을 재사용해 프론트엔드 전역의 신뢰성 상태 표기를 일관되게 유지하고, 백엔드 DTO 필드 변경 시 TypeScript 컴파일 타임에 즉시 드리프트를 탐지한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-PPR-MDL-001`의 도메인 타입을 import하고, `CL-ING-API-001`·`CL-ING-HOK-001`에서 참조된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `PaperImportResponseDto` 및 `docs/api/openapi.yaml`의 `PaperImportRequest`/`PaperImportResponse` 스키마와 필드명·nullability를 항상 1:1로 동기화한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-103`, `NFR-09`, Stage 4 v2.3)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-MDL-001`
- **소스 파일:** [`frontend/src/features/ingestion/model/ingestionTypes.ts`](../../../../frontend/src/features/ingestion/model/ingestionTypes.ts) (`39줄`, `ts`)
- **Bounded Context / Layer:** `ingestion` / `model`
- **요구사항:** `FR-103`, `NFR-09`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-MDL-001`](../paper/CL-PPR-MDL-001.md) — 논문 검색·요약 응답, 분야 프로파일, 동료심사 신뢰 등급 도메인 타입 정의 (`paper/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-API-001`](CL-ING-API-001.md) — 실시간 DOI/arXiv/OpenAlex 논문 Import REST API 클라이언트 (`ingestion/api`)
- [`CL-ING-HOK-001`](CL-ING-HOK-001.md) — 실시간 논문 Import 상태·AbortController·SSRF 오류 안내 관리 훅 (`ingestion/hooks`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/features/ingestion/components/PaperImportBar.test.tsx`](../../../../frontend/src/features/ingestion/components/PaperImportBar.test.tsx)
<!-- AUTO-INDEX:END -->
