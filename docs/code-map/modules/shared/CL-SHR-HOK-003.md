---
id: CL-SHR-HOK-003
feature: shared
layer: hooks
file: frontend/src/shared/hooks/useUrlDeepLink.ts
reqs: [NFR-06]
pattern: CustomHook
---

# CL-SHR-HOK-003 — `useUrlDeepLink`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** URL 쿼리 `?paperId=<양의 정수>`를 초기 파싱하고 선택 변경 시 `history.replaceState`로 동기화한다.
- **비책임 (Does NOT Own):** 논문 상세 API 조회 및 연구 노트 영속화.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `^[1-9][0-9]*$` 및 `Number.isSafeInteger`를 통과한 양의 정수만 채택하며 비정상 값은 `null`로 무시한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 브라우저 히스토리 사이드이펙트를 `App.tsx`에서 분리해 테스트 용이성과 가독성을 확보했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-SHR-CMP-001`(`App.tsx`)이 `selectedPaperId` 단일 소스로 소비한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `pushState` 대신 `replaceState`를 유지해 브라우저 뒤로가기 스택을 오염시키지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: Stage 3 (`v2.2`) 최초 작성 (`NFR-06`)


<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-HOK-003`
- **소스 파일:** [`frontend/src/shared/hooks/useUrlDeepLink.ts`](../../../../frontend/src/shared/hooks/useUrlDeepLink.ts) (`46줄`, `ts`)
- **Bounded Context / Layer:** `shared` / `hooks`
- **요구사항:** `NFR-06`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-SHR-CMP-001`](CL-SHR-CMP-001.md) — CiteLens v2.3 통합 워크벤치 셸(헤더 + Import + 프리셋 + 검색/관점 + Diff/저자궤적 + 트리 + 노트 + 푸터) (`shared/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/shared/hooks/useUrlDeepLink.test.ts`](../../../../frontend/src/shared/hooks/useUrlDeepLink.test.ts)
<!-- AUTO-INDEX:END -->
