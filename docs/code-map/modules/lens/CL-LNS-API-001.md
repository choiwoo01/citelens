---
id: CL-LNS-API-001
feature: lens
layer: api
file: frontend/src/features/lens/api/lensApi.ts
reqs: [FR-401, FR-402]
pattern: ApiClient
---

# CL-LNS-API-001 — `lensApi`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 5축 저자 관점 조회 및 초록 기반 분석 실행 REST 클라이언트.
- **비책임 (Does NOT Own):** 타 계층·타 Bounded Context의 영속성·UI·외부 프로토콜 세부 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **소스 파일:** `frontend/src/features/lens/api/lensApi.ts`
- **패턴 / 계층:** `ApiClient` (`lens` / `api`)
- **불변식:** 생성자/컴팩트 생성자 검증 및 `@citelens-*` 의존성 선언 일치 유지.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `ApiClient` 패턴으로 파일 응집도를 높이고 변경 폭발 반경(Blast Radius)을 단일 책임 파일로 격리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 하단 `AUTO-INDEX` 블록에 실제 코드 `import`, 선언 의존성, 역참조 호출자(`used_by`), 크로스스택 링크, 연관 테스트가 자동 주입된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 수정 전 `query_index.py --impact CL-LNS-API-001`로 직·간접 영향 범위를 확인하고, 의존성 변경 시 `@citelens-depends-on`과 `index_codebase.py --sync`를 함께 수행한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: `v1.0` 핵심 기능 구현 최초 작성 (`FR-401, FR-402`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-API-001`
- **소스 파일:** [`frontend/src/features/lens/api/lensApi.ts`](../../../../frontend/src/features/lens/api/lensApi.ts) (`56줄`, `ts`)
- **Bounded Context / Layer:** `lens` / `api`
- **요구사항:** `FR-401`, `FR-402`, `FR-502`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-MDL-001`](CL-LNS-MDL-001.md) — 저자 관점 5축, 원문 문장 근거 검증(Evidence Jump 문맥·OA URL 포함), 작업 상태 타입 (`lens/model`, `code_import`)
- [`CL-SHR-API-001`](../shared/CL-SHR-API-001.md) — RFC 7807 오류 파싱 포함 타입 안전 HTTP 클라이언트 및 시스템 메타 조회 (`shared/api`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-HOK-001`](CL-LNS-HOK-001.md) — 저자 관점 5축 조회(204 무소음)·선택형 자동 초록 분석·본문 비동기 폴링 훅 (`lens/hooks`)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-JOB-AIN-002`](../analysisjob/CL-JOB-AIN-002.md) — 공유 엔드포인트 `GET /api/v1/jobs/{param}` (`analysisjob/adapter-in`)
- [`CL-LNS-AIN-003`](CL-LNS-AIN-003.md) — 공유 엔드포인트 `GET /api/v1/papers/{param}/lens` (`lens/adapter-in`)
- [`CL-LNS-AIN-003`](CL-LNS-AIN-003.md) — 공유 엔드포인트 `POST /api/v1/papers/{param}/lens/jobs` (`lens/adapter-in`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
