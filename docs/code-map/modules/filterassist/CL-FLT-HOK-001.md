---
id: CL-FLT-HOK-001
feature: filterassist
layer: hooks
file: frontend/src/features/filterassist/hooks/useFilterAssist.ts
reqs: [FR-201, FR-202, FR-203]
pattern: DataHook
---

# CL-FLT-HOK-001 — `useFilterAssist.ts`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 자연어 질문 입력, 분야 프로파일, 동료심사 필터, 추천 실행(`runPreview`), 로딩/오류 상태를 관리한다.
- **비책임 (Does NOT Own):** JSX 레이아웃 및 직접 `fetch` 호출.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `useFilterAssist()`
- **불변식 (Invariants):** 마운트 시 자동 API 호출 없음. `peerReviewedOnly` 기본값 `true`.
- **실패 / 예외 정책:** 2자 미만 입력 시 서버 호출 전 한국어 오류 메시지 설정.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** DataHook
- **선택 이유:** 프레젠테이션 컴포넌트에서 비동기 상태 전이를 분리한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-FLT-API-001`을 호출하고 `CL-FLT-CMP-001`에 상태를 제공한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 초기 마운트 자동 호출을 추가하면 `App.test.tsx` fetch 모킹 계약을 깨뜨린다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-201`, `FR-202`, `FR-203`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-HOK-001`
- **소스 파일:** [`frontend/src/features/filterassist/hooks/useFilterAssist.ts`](../../../../frontend/src/features/filterassist/hooks/useFilterAssist.ts) (`58줄`, `ts`)
- **Bounded Context / Layer:** `filterassist` / `hooks`
- **요구사항:** `FR-201`, `FR-202`, `FR-203`

### 정방향 의존 문서 (`depends_on`)
- [`CL-FLT-API-001`](CL-FLT-API-001.md) — 자연어 필터 프리셋 추천 및 Dry-Run 미리보기 POST API 클라이언트 (`filterassist/api`, `code_import`)
- [`CL-FLT-MDL-001`](CL-FLT-MDL-001.md) — 자연어 필터 추천 3종 프리셋·Dry-Run·자동 완화 이력 타입 정의 (`filterassist/model`, `code_import`)
- [`CL-PPR-MDL-001`](../paper/CL-PPR-MDL-001.md) — 논문 검색·요약 응답, 분야 프로파일, 동료심사 신뢰 등급 도메인 타입 정의 (`paper/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-CMP-001`](CL-FLT-CMP-001.md) — 자연어 입력 3종 필터 프리셋 추천·Dry-Run·FR-101 적용·자동 완화 이력 패널 (`filterassist/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
