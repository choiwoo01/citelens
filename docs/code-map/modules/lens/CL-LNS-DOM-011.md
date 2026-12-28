---
id: CL-LNS-DOM-011
feature: lens
layer: domain
file: backend/src/main/java/com/citelens/lens/domain/AuthorTrajectory.java
reqs: [FR-404, NFR-04]
pattern: DomainAggregate
---

# CL-LNS-DOM-011 — 저자 관점 진화 궤적 불변 모델, OpenAlex Author ID 정규화 및 지문 계산기

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 저자 관점 진화 궤적 불변 모델, OpenAlex Author ID 정규화 및 지문 계산기
- **비책임 (Does NOT Own):** 원문 문장 근거 검증(AuthorTrajectoryVerifier 담당) 및 DB/LLM 연동

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `normalizeAuthorId`, `computeSourceFingerprint`, `AuthorProfile`, `RepresentativePaper`, `TrajectoryShift`, `TrajectoryView`
- **불변식 (Invariants):** `^A[0-9]{1,32}$` 형식 검증, 대표작 2~6편, `sourceFingerprint`는 `promptVersion`과 논문별 `paperId:sourceMode:createdAtMs` SHA-256.
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** DomainAggregate (Pure Java 21)
- **선택 이유:** URL 형태나 잘못된 Author ID 입력을 도메인 진입 즉시 차단하고 궤적 stale 판정을 결정론적으로 만든다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-404, NFR-04)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-DOM-011`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/domain/AuthorTrajectory.java`](../../../../backend/src/main/java/com/citelens/lens/domain/AuthorTrajectory.java) (`145줄`, `java`)
- **Bounded Context / Layer:** `lens` / `domain`
- **요구사항:** `FR-404`, `NFR-04`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-AIN-006`](CL-LNS-AIN-006.md) — 논문 저자 목록 및 저자 관점 진화 궤적 OpenAPI 1:1 매핑 응답 DTO (`lens/adapter-in`)
- [`CL-LNS-AIN-007`](CL-LNS-AIN-007.md) — 논문 소속 저자 조회 및 저자 관점 진화 궤적 조회·생성 REST 컨트롤러 (`lens/adapter-in`)
- [`CL-LNS-AOU-007`](CL-LNS-AOU-007.md) — 저자 목록(EXISTS 최적화)·동료심사 대표 분석 논문(id DESC)·author_trajectories 영속 어댑터 (`lens/adapter-out`)
- [`CL-LNS-AOU-008`](CL-LNS-AOU-008.md) — Gemini 저자 관점 진화 궤적 어댑터(월간 예산 가드·10K자 상한·응답 1MB 상한·CircuitBreaker) (`lens/adapter-out`)
- [`CL-LNS-APP-005`](CL-LNS-APP-005.md) — 논문 소속 저자 목록 조회 핸들러 (`lens/application`)
- [`CL-LNS-APP-006`](CL-LNS-APP-006.md) — 저장된 저자 관점 진화 궤적 조회 및 최신 지문 대비 stale 판정 핸들러 (`lens/application`)
- [`CL-LNS-APP-007`](CL-LNS-APP-007.md) — 저자 대표 분석 논문(2~6편) 기반 관점 진화 궤적 Single-Flight 생성·지문 캐시·검증 핸들러 (`lens/application`)
- [`CL-LNS-DOM-012`](CL-LNS-DOM-012.md) — 저자 관점 진화 궤적의 논문 쌍·연대순·축·문장 ID((paperId, sentenceId)) 및 UTF-8 바이트 상한 검증기 (`lens/domain`)
- [`CL-LNS-PIN-005`](CL-LNS-PIN-005.md) — 단일 논문 소속 저자 목록 및 분석 완료 논문 수 조회 인바운드 포트 (`lens/port-in`)
- [`CL-LNS-PIN-006`](CL-LNS-PIN-006.md) — 저장된 저자 관점 진화 궤적 조회 인바운드 포트 (`lens/port-in`)
- [`CL-LNS-PIN-007`](CL-LNS-PIN-007.md) — 저자 관점 진화 궤적 생성·검증·영속 유스케이스 인바운드 포트 (`lens/port-in`)
- [`CL-LNS-POU-007`](CL-LNS-POU-007.md) — 저자 프로필·대표 분석 논문(2~6편)·궤적 영속 아웃바운드 포트 (`lens/port-out`)
- [`CL-LNS-POU-008`](CL-LNS-POU-008.md) — 외부 LLM(Gemini) 저자 관점 진화 궤적 추출 아웃바운드 포트 (`lens/port-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
