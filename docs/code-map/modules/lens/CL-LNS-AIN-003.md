---
id: CL-LNS-AIN-003
feature: lens
layer: adapter-in
file: backend/src/main/java/com/citelens/lens/adapter/in/web/PaperLensController.java
reqs: [FR-401, FR-402, FR-502]
pattern: RestController
---

# CL-LNS-AIN-003 — `PaperLensController`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 저자 관점 5축 조회 및 초록 기반 분석 실행(v1.0 Baseline) REST 컨트롤러.
- **비책임 (Does NOT Own):** 타 계층·타 Bounded Context의 영속성·UI·외부 프로토콜 세부 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **소스 파일:** `backend/src/main/java/com/citelens/lens/adapter/in/web/PaperLensController.java`
- **패턴 / 계층:** `RestController` (`lens` / `adapter-in`)
- **불변식:** 생성자/컴팩트 생성자 검증 및 `@citelens-*` 의존성 선언 일치 유지.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `RestController` 패턴으로 파일 응집도를 높이고 변경 폭발 반경(Blast Radius)을 단일 책임 파일로 격리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 하단 `AUTO-INDEX` 블록에 실제 코드 `import`, 선언 의존성, 역참조 호출자(`used_by`), 크로스스택 링크, 연관 테스트가 자동 주입된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 수정 전 `query_index.py --impact CL-LNS-AIN-003`로 직·간접 영향 범위를 확인하고, 의존성 변경 시 `@citelens-depends-on`과 `index_codebase.py --sync`를 함께 수행한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: `v1.0` 핵심 기능 구현 최초 작성 (`FR-401, FR-402, FR-502`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-AIN-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/adapter/in/web/PaperLensController.java`](../../../../backend/src/main/java/com/citelens/lens/adapter/in/web/PaperLensController.java) (`89줄`, `java`)
- **Bounded Context / Layer:** `lens` / `adapter-in`
- **요구사항:** `FR-401`, `FR-402`, `FR-502`

### 정방향 의존 문서 (`depends_on`)
- [`CL-JOB-DOM-002`](../analysisjob/CL-JOB-DOM-002.md) — 저자 관점 분석 대상 모드(FULL_TEXT, ABSTRACT_FALLBACK) 열거형 (`analysisjob/domain`, `code_import`)
- [`CL-JOB-PIN-001`](../analysisjob/CL-JOB-PIN-001.md) — 저자 관점 비동기 분석 작업 멱등 등록(Outbox) 인바운드 포트 (`analysisjob/port-in`, `code_import`)
- [`CL-LNS-AIN-001`](CL-LNS-AIN-001.md) — PaperLensResponse OpenAPI 1:1 매핑 응답 DTO (`lens/adapter-in`, `declared`)
- [`CL-LNS-AIN-002`](CL-LNS-AIN-002.md) — AnalysisJobResponse OpenAPI 1:1 매핑 응답 DTO (`lens/adapter-in`, `declared`)
- [`CL-LNS-DOM-004`](CL-LNS-DOM-004.md) — 5축 저자 관점 분석 결과 불변 도메인 모델 (`lens/domain`, `code_import`)
- [`CL-LNS-PIN-001`](CL-LNS-PIN-001.md) — 저장된 저자 관점 5축 결과 조회 유스케이스 포트 (`lens/port-in`, `code_import`)
- [`CL-LNS-PIN-002`](CL-LNS-PIN-002.md) — 초록 기반 5축 저자 관점 추출 작업 실행(v1.0 동기 Baseline) 유스케이스 포트 (`lens/port-in`, `code_import`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-LNS-API-001`](CL-LNS-API-001.md) — 공유 엔드포인트 `GET /api/v1/papers/{param}/lens` (`lens/api`)
- [`CL-LNS-API-001`](CL-LNS-API-001.md) — 공유 엔드포인트 `POST /api/v1/papers/{param}/lens/jobs` (`lens/api`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
