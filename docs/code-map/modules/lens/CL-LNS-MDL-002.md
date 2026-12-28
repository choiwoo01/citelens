---
id: CL-LNS-MDL-002
feature: lens
layer: model
file: frontend/src/features/lens/model/diffAndTrajectoryTypes.ts
reqs: [FR-403, FR-404]
pattern: Model
---

# CL-LNS-MDL-002 — Diff Lens 및 저자 관점 진화 궤적 타입 정의

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `FR-403`(Diff Lens 5축 비교 매트릭스·합의/상충/연구 공백 종합·Outbox 큐잉) 및 `FR-404`(소속 저자 목록·연대기 관점 변화 궤적) OpenAPI/Java DTO와 1:1로 대응하는 불변 TypeScript 타입을 정의한다.
- **비책임 (Does NOT Own):** API 호출, 훅 상태, 렌더링 로직은 담당하지 않는다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `LensAxisName`, `DiffLensRequest`, `DiffLensResponse`, `DiffMatrixRow`, `DiffSynthesis`, `PaperAuthorsResponse`, `AuthorTrajectoryResponse`, `TrajectoryShift`, `TrajectoryEvidenceRef`.
- **불변식 (Invariants):** 모든 프로퍼티는 `readonly`이며 `any`가 없다. `EvidenceSnippet`, `LensSourceMode`는 `CL-LNS-MDL-001`에서, `ReviewStatus`는 `CL-PPR-MDL-001`에서 재사용한다.
- **실패 / 예외 정책:** 순수 타입 모듈로 런타임 예외를 발생시키지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** Model (불변 DTO Contract)
- **선택 이유:** `DiffLensResponseDto` 및 `AuthorTrajectoryResponseDto`와 1:1 계약 일치를 컴파일 타임에 보장하고, 기존 `CL-LNS-MDL-001`의 파일 크기 비대화를 방지한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-LNS-MDL-001`, `CL-PPR-MDL-001`에 의존하며 `CL-LNS-API-002`, `CL-LNS-HOK-002`, `CL-LNS-HOK-003`, `CL-LNS-CMP-003`이 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `DiffMatrixCell.status`는 `'VERIFIED' | 'OMITTED_UNVERIFIED' | 'MISSING'`, `TrajectoryShift.verificationStatus`는 `'VERIFIED' | 'OMITTED_UNVERIFIED'`를 백엔드와 항상 동일하게 유지한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-403`, `FR-404`, Stage 4 v2.3)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-MDL-002`
- **소스 파일:** [`frontend/src/features/lens/model/diffAndTrajectoryTypes.ts`](../../../../frontend/src/features/lens/model/diffAndTrajectoryTypes.ts) (`149줄`, `ts`)
- **Bounded Context / Layer:** `lens` / `model`
- **요구사항:** `FR-403`, `FR-404`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-MDL-001`](CL-LNS-MDL-001.md) — 저자 관점 5축, 원문 문장 근거 검증(Evidence Jump 문맥·OA URL 포함), 작업 상태 타입 (`lens/model`, `code_import`)
- [`CL-PPR-MDL-001`](../paper/CL-PPR-MDL-001.md) — 논문 검색·요약 응답, 분야 프로파일, 동료심사 신뢰 등급 도메인 타입 정의 (`paper/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-API-002`](CL-LNS-API-002.md) — Diff Lens 비교·종합 및 저자 목록·관점 진화 궤적 REST API 클라이언트 (`lens/api`)
- [`CL-LNS-CMP-003`](CL-LNS-CMP-003.md) — 다중 논문(2~5편) 5축 비교 매트릭스·합의/상충/연구 공백 종합·Outbox 일괄 큐잉 패널 (`lens/components`)
- [`CL-LNS-HOK-002`](CL-LNS-HOK-002.md) — Diff Lens 비교 바구니(2~5편)·0-LLM 매트릭스·종합·Outbox 일괄 큐잉 훅 (`lens/hooks`)
- [`CL-LNS-HOK-003`](CL-LNS-HOK-003.md) — 논문 소속 저자 조회 및 저자 관점 진화 궤적 조회(204 무소음)·생성 훅 (`lens/hooks`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/features/lens/components/AuthorTrajectoryPanel.test.tsx`](../../../../frontend/src/features/lens/components/AuthorTrajectoryPanel.test.tsx)
- [`frontend/src/features/lens/components/DiffLensPanel.test.tsx`](../../../../frontend/src/features/lens/components/DiffLensPanel.test.tsx)
<!-- AUTO-INDEX:END -->
