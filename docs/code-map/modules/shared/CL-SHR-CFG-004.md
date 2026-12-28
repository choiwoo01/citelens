---
id: CL-SHR-CFG-004
feature: shared
layer: config
file: frontend/src/main.tsx
reqs: [INFRA]
pattern: BootstrapEntry
---

# CL-SHR-CFG-004 — `main.tsx`

## 1. 책임과 비책임 경계
- **책임:** React 18 `createRoot`를 `#root` DOM에 마운트하는 단일 진입점.
- **비책임:** 비즈니스 상태 관리 및 라우팅 로직.

## 2. 공개 계약 및 불변식
- `#root` 요소 미존재 시 즉시 명시적 `Error`를 발생시킨다.

## 3. 적용 OOP 패턴 및 선택 근거
- 앱 부트스트랩과 뷰 트리를 분리해 테스트 용이성을 높인다.

## 4. 연관 컴포넌트 상호작용
- `CL-SHR-CMP-001`(`App.tsx`)을 렌더링한다.

## 5. 수정 시 에이전트 주의사항
- `StrictMode`를 유지해 개발 중 부수효과 버그를 조기 검출한다.

## 6. 변경 이력
- `2026-12-23`: `v1.0` 스캐폴딩 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-CFG-004`
- **소스 파일:** [`frontend/src/main.tsx`](../../../../frontend/src/main.tsx) (`25줄`, `ts`)
- **Bounded Context / Layer:** `shared` / `config`
- **요구사항:** `INFRA`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-CMP-001`](CL-SHR-CMP-001.md) — CiteLens v2.3 통합 워크벤치 셸(헤더 + Import + 프리셋 + 검색/관점 + Diff/저자궤적 + 트리 + 노트 + 푸터) (`shared/components`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java)
- [`backend/src/test/java/com/citelens/paper/domain/PaperDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/paper/domain/PaperDomainUnitTest.java)
- [`frontend/src/features/dependencytree/hooks/useDependencyTreeHooks.test.ts`](../../../../frontend/src/features/dependencytree/hooks/useDependencyTreeHooks.test.ts)
<!-- AUTO-INDEX:END -->
