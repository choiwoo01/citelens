---
id: CL-FLT-MDL-001
feature: filterassist
layer: model
file: frontend/src/features/filterassist/model/filterAssistTypes.ts
reqs: [FR-201, FR-202, FR-203]
pattern: Model
---

# CL-FLT-MDL-001 — `filterAssistTypes.ts`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `POST /api/v1/filter-assist/preview` 요청·응답 도메인 타입(`PresetType`, `CountMode`, `FilterPresetPreview` 등)을 정의한다.
- **비책임 (Does NOT Own):** HTTP 호출 및 UI 렌더링.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `FilterAssistRequest`, `FilterAssistPreviewResponse`
- **불변식 (Invariants):** `openapi.yaml`과 필드명·nullability 1:1 일치.
- **실패 / 예외 정책:** 없음.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** Pure TS Model
- **선택 이유:** `any` 없이 엄격한 컴파일 타임 계약을 보장한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-PPR-MDL-001`의 공용 모델 타입을 재사용한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `components/`, `hooks/`, `api/`를 import하지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-201`, `FR-202`, `FR-203`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-MDL-001`
- **소스 파일:** [`frontend/src/features/filterassist/model/filterAssistTypes.ts`](../../../../frontend/src/features/filterassist/model/filterAssistTypes.ts) (`67줄`, `ts`)
- **Bounded Context / Layer:** `filterassist` / `model`
- **요구사항:** `FR-201`, `FR-202`, `FR-203`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-MDL-001`](../paper/CL-PPR-MDL-001.md) — 논문 검색·요약 응답, 분야 프로파일, 동료심사 신뢰 등급 도메인 타입 정의 (`paper/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-API-001`](CL-FLT-API-001.md) — 자연어 필터 프리셋 추천 및 Dry-Run 미리보기 POST API 클라이언트 (`filterassist/api`)
- [`CL-FLT-CMP-001`](CL-FLT-CMP-001.md) — 자연어 입력 3종 필터 프리셋 추천·Dry-Run·FR-101 적용·자동 완화 이력 패널 (`filterassist/components`)
- [`CL-FLT-HOK-001`](CL-FLT-HOK-001.md) — 자연어 필터 추천 입력·실행·오류 상태 관리 React 훅 (`filterassist/hooks`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
