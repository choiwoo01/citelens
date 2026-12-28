---
id: CL-SHR-HOK-001
feature: shared
layer: hooks
file: frontend/src/shared/hooks/useSystemMeta.ts
reqs: [NFR-06]
pattern: DataHook
---

# CL-SHR-HOK-001 — `useSystemMeta.ts`

## 1. 책임과 비책임 경계
- **책임:** `fetchSystemMeta` 비동기 호출과 `AbortController` 정리, 로딩·성공·오류 상태 캡슐화.
- **비책임:** UI 마크업 렌더링.

## 2. 공개 계약 및 불변식
- 반환형 `SystemMetaState`: `{ data, loading, errorMessage }`.

## 3. 적용 OOP 패턴 및 선택 근거
- `hooks/` 계층에 비동기 상태 수명주기를 모아 `components/`를 순수 뷰로 유지한다.

## 4. 연관 컴포넌트 상호작용
- `CL-SHR-API-001`, `CL-SHR-MDL-001`을 호출하고 `CL-SHR-CMP-001`(`App.tsx`)이 소비한다.

## 5. 수정 시 에이전트 주의사항
- 언마운트 시 `AbortController.abort()`가 항상 호출되도록 유지한다.

## 6. 변경 이력
- `2026-12-23`: `v1.0` 스캐폴딩 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-HOK-001`
- **소스 파일:** [`frontend/src/shared/hooks/useSystemMeta.ts`](../../../../frontend/src/shared/hooks/useSystemMeta.ts) (`45줄`, `ts`)
- **Bounded Context / Layer:** `shared` / `hooks`
- **요구사항:** `NFR-06`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-API-001`](CL-SHR-API-001.md) — RFC 7807 오류 파싱 포함 타입 안전 HTTP 클라이언트 및 시스템 메타 조회 (`shared/api`, `code_import`)
- [`CL-SHR-MDL-001`](CL-SHR-MDL-001.md) — RFC 7807 ProblemDetail 및 시스템 메타 공용 타입 정의 (`shared/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-SHR-CMP-001`](CL-SHR-CMP-001.md) — CiteLens v2.3 통합 워크벤치 셸(헤더 + Import + 프리셋 + 검색/관점 + Diff/저자궤적 + 트리 + 노트 + 푸터) (`shared/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
