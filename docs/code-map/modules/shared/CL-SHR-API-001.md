---
id: CL-SHR-API-001
feature: shared
layer: api
file: frontend/src/shared/api/httpClient.ts
reqs: [SHARED, NFR-06]
pattern: ApiClient
---

# CL-SHR-API-001 — `httpClient.ts`

## 1. 책임과 비책임 경계
- **책임:** 타입 안전 `fetch` 래퍼, RFC 7807 `ProblemDetail` 에러 파싱(`ApiError`), `GET /api/v1/system/meta` 호출.
- **비책임:** React 컴포넌트 렌더링 및 상태 훅 관리.

## 2. 공개 계약 및 불변식
- `apiGetJson<T>(path, signal?)`, `apiPostJson<T>(path, body?, signal?)`, `fetchSystemMeta(signal?)`, `ApiError`
- 타입 가드 `isProblemDetail`로 `unknown` 응답을 안전 검증(`any` 미사용).

## 3. 적용 OOP 패턴 및 선택 근거
- 모든 HTTP 호출을 `api/` 계층에 격리해 컴포넌트가 네트워크 세부사항을 알지 않도록 한다.

## 4. 연관 컴포넌트 상호작용
- 백엔드 `CL-SHR-AIN-002`(`SystemMetaController`)와 `GET /api/v1/system/meta` 크로스스택 자동 링크로 연결된다.

## 5. 수정 시 에이전트 주의사항
- `api/` 계층에서 `hooks/`, `components/` import 금지.

## 6. 변경 이력
- `2026-12-23`: `v1.0` 스캐폴딩 최초 작성
- `2026-12-23`: `v1.0` 핵심 기능 — `apiPostJson<T>` 헬퍼 추가

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-API-001`
- **소스 파일:** [`frontend/src/shared/api/httpClient.ts`](../../../../frontend/src/shared/api/httpClient.ts) (`122줄`, `ts`)
- **Bounded Context / Layer:** `shared` / `api`
- **요구사항:** `NFR-06`, `SHARED`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-MDL-001`](CL-SHR-MDL-001.md) — RFC 7807 ProblemDetail 및 시스템 메타 공용 타입 정의 (`shared/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-API-001`](../filterassist/CL-FLT-API-001.md) — 자연어 필터 프리셋 추천 및 Dry-Run 미리보기 POST API 클라이언트 (`filterassist/api`)
- [`CL-LNS-API-001`](../lens/CL-LNS-API-001.md) — 5축 저자 관점 조회·비동기 본문 분석 등록·초록 동기 분석·작업 폴링 클라이언트 (`lens/api`)
- [`CL-LNS-HOK-001`](../lens/CL-LNS-HOK-001.md) — 저자 관점 5축 조회(204 무소음)·선택형 자동 초록 분석·본문 비동기 폴링 훅 (`lens/hooks`)
- [`CL-PPR-API-001`](../paper/CL-PPR-API-001.md) — 고급 필터·분야 프로파일·동료심사·Keyset 페이징 논문 검색 REST 클라이언트 (`paper/api`)
- [`CL-SHR-HOK-001`](CL-SHR-HOK-001.md) — 시스템 메타 정보 조회 상태(loading/data/error) 관리 React 훅 (`shared/hooks`)
- [`CL-TRE-API-001`](../dependencytree/CL-TRE-API-001.md) — 의존성 트리 DAG·연관 논문·철회 폭발 반경 조회 REST 클라이언트 (`dependencytree/api`)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-SHR-AIN-002`](CL-SHR-AIN-002.md) — 공유 엔드포인트 `GET /api/v1/system/meta` (`shared/adapter-in`)

### 연관 테스트 파일
- [`frontend/src/shared/api/httpClient.test.ts`](../../../../frontend/src/shared/api/httpClient.test.ts)
<!-- AUTO-INDEX:END -->
