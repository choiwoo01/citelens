---
id: CL-LNS-APP-004
feature: lens
layer: application
file: backend/src/main/java/com/citelens/lens/application/service/ComparePaperLensesHandler.java
reqs: [FR-403, FR-502, NFR-04]
pattern: UseCaseHandler
---

# CL-LNS-APP-004 — 0-LLM 5축 비교 매트릭스·미분석 Outbox 일괄 큐잉(`CL-JOB-PIN-001`)·버전 해시 캐시 종합 핸들러

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 0-LLM 5축 비교 매트릭스·미분석 Outbox 일괄 큐잉(`CL-JOB-PIN-001`)·버전 해시 캐시 종합 핸들러
- **비책임 (Does NOT Own):** HTTP 매핑 및 SQL 구현

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `DiffLensResult execute(Command command)`
- **불변식 (Invariants):** 2~5편 검증, `RETRACTED`/`EXCLUDED_NOISE` `422`, 종합 시 분석 완료 논문 >= 2편 필수, `@Transactional` 미선언.
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** 1-UseCase-1-Handler
- **선택 이유:** 외부 LLM 호출을 트랜잭션 밖에 두고 타 Feature `port.in` 경계만 합법 참조한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-403, FR-502, NFR-04)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-APP-004`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/application/service/ComparePaperLensesHandler.java`](../../../../backend/src/main/java/com/citelens/lens/application/service/ComparePaperLensesHandler.java) (`248줄`, `java`)
- **Bounded Context / Layer:** `lens` / `application`
- **요구사항:** `FR-403`, `FR-502`, `NFR-04`

### 정방향 의존 문서 (`depends_on`)
- [`CL-JOB-DOM-002`](../analysisjob/CL-JOB-DOM-002.md) — 저자 관점 분석 대상 모드(FULL_TEXT, ABSTRACT_FALLBACK) 열거형 (`analysisjob/domain`, `code_import`)
- [`CL-JOB-PIN-001`](../analysisjob/CL-JOB-PIN-001.md) — 저자 관점 비동기 분석 작업 멱등 등록(Outbox) 인바운드 포트 (`analysisjob/port-in`, `code_import`)
- [`CL-LNS-DOM-001`](CL-LNS-DOM-001.md) — 단일 논문 저자 관점 5축 코드 열거형 (`lens/domain`, `code_import`)
- [`CL-LNS-DOM-004`](CL-LNS-DOM-004.md) — 5축 저자 관점 분석 결과 불변 도메인 모델 (`lens/domain`, `code_import`)
- [`CL-LNS-DOM-010`](CL-LNS-DOM-010.md) — 다중 논문 5축 비교 매트릭스(Diff Lens) 불변 모델, 버전 포함 SHA-256 해시 및 ID/바이트 정제기 (`lens/domain`, `code_import`)
- [`CL-LNS-PIN-004`](CL-LNS-PIN-004.md) — 다중 논문 5축 비교 매트릭스 및 종합(합의/상충/연구 공백) 유스케이스 인바운드 포트 (`lens/port-in`, `code_import`)
- [`CL-LNS-POU-005`](CL-LNS-POU-005.md) — Diff Lens 배치 메타/관점 조회 및 SHA-256 종합 캐시 영속 포트 (`lens/port-out`, `code_import`)
- [`CL-LNS-POU-006`](CL-LNS-POU-006.md) — 외부 LLM(Gemini) Diff Lens 합의·상충·연구 공백 종합 포트 (`lens/port-out`, `code_import`)
- [`CL-LNS-POU-009`](CL-LNS-POU-009.md) — Diff Lens·저자 궤적 캐시 스탬피드 방지용 UUID 토큰 기반 분산 Single-Flight 락 포트 (`lens/port-out`, `code_import`)
- [`CL-PPR-DOM-014`](../paper/CL-PPR-DOM-014.md) — 동료심사 및 사후 철회 신뢰성 등급 상태 열거형 (`paper/domain`, `code_import`)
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
