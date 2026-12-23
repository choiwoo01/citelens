---
id: CL-LNS-APP-002
feature: lens
layer: application
file: backend/src/main/java/com/citelens/lens/application/service/ExtractAbstractLensHandler.java
reqs: [FR-401, FR-502, NFR-03]
pattern: UseCaseHandler
---

# CL-LNS-APP-002 — `ExtractAbstractLensHandler`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 멱등 확인 및 외부 LLM 호출(트랜잭션 분리) 기반 초록 관점 추출 핸들러.
- **비책임 (Does NOT Own):** 타 계층·타 Bounded Context의 영속성·UI·외부 프로토콜 세부 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **소스 파일:** `backend/src/main/java/com/citelens/lens/application/service/ExtractAbstractLensHandler.java`
- **패턴 / 계층:** `UseCaseHandler` (`lens` / `application`)
- **불변식:** 생성자/컴팩트 생성자 검증 및 `@citelens-*` 의존성 선언 일치 유지.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `UseCaseHandler` 패턴으로 파일 응집도를 높이고 변경 폭발 반경(Blast Radius)을 단일 책임 파일로 격리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 하단 `AUTO-INDEX` 블록에 실제 코드 `import`, 선언 의존성, 역참조 호출자(`used_by`), 크로스스택 링크, 연관 테스트가 자동 주입된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 수정 전 `query_index.py --impact CL-LNS-APP-002`로 직·간접 영향 범위를 확인하고, 의존성 변경 시 `@citelens-depends-on`과 `index_codebase.py --sync`를 함께 수행한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: `v1.0` 핵심 기능 구현 최초 작성 (`FR-401, FR-502, NFR-03`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-APP-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/application/service/ExtractAbstractLensHandler.java`](../../../../backend/src/main/java/com/citelens/lens/application/service/ExtractAbstractLensHandler.java) (`108줄`, `java`)
- **Bounded Context / Layer:** `lens` / `application`
- **요구사항:** `FR-401`, `FR-402`, `FR-502`, `NFR-03`, `NFR-04`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-DOM-001`](CL-LNS-DOM-001.md) — 단일 논문 저자 관점 5축 코드 열거형 (`lens/domain`, `code_import`)
- [`CL-LNS-DOM-002`](CL-LNS-DOM-002.md) — 관점 축 검증 결과(Verified | OmittedUnverified) sealed interface (`lens/domain`, `code_import`)
- [`CL-LNS-DOM-004`](CL-LNS-DOM-004.md) — 5축 저자 관점 분석 결과 불변 도메인 모델 (`lens/domain`, `code_import`)
- [`CL-LNS-DOM-005`](CL-LNS-DOM-005.md) — 초록 기반 관점 추출용 논문 입력 스냅샷 record (동료심사 상태 포함) (`lens/domain`, `code_import`)
- [`CL-LNS-DOM-006`](CL-LNS-DOM-006.md) — 문장 ID(sec{N}_s{M}) 앵커링된 원문 문서 및 초록 분할 불변 모델 (`lens/domain`, `code_import`)
- [`CL-LNS-DOM-008`](CL-LNS-DOM-008.md) — NFKC·합자·하이픈·인용괄호 정규화 기반 문장 ID 원문 근거 검증기(>=0.90 치환) (`lens/domain`, `code_import`)
- [`CL-LNS-PIN-002`](CL-LNS-PIN-002.md) — 초록 기반 5축 저자 관점 추출 작업 실행(v1.0 동기 Baseline) 유스케이스 포트 (`lens/port-in`, `code_import`)
- [`CL-LNS-POU-001`](CL-LNS-POU-001.md) — 저자 관점 및 완료 작업 레코드 영속화 포트 (`lens/port-out`, `code_import`)
- [`CL-LNS-POU-002`](CL-LNS-POU-002.md) — 관점 추출용 논문 초록 및 본문 후보 메타 스냅샷 조회 포트 (`lens/port-out`, `code_import`)
- [`CL-LNS-POU-003`](CL-LNS-POU-003.md) — 외부 LLM(Gemini) 5축 저자 관점 추출 및 단일 축 재시도 포트 (`lens/port-out`, `code_import`)
- [`CL-SHR-CFG-003`](../shared/CL-SHR-CFG-003.md) — Gemini, 프롬프트 버전, Dry-Run, 학술 API, GROBID, 비동기 작업 설정 불변 record (`shared/config`, `code_import`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
