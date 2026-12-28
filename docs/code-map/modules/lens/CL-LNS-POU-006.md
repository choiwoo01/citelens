---
id: CL-LNS-POU-006
feature: lens
layer: port-out
file: backend/src/main/java/com/citelens/lens/application/port/out/DiffSynthesisLlmPort.java
reqs: [FR-403, NFR-05]
pattern: OutboundPort
---

# CL-LNS-POU-006 — 외부 LLM Diff Lens 합의·상충·연구 공백 종합 아웃바운드 포트

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 외부 LLM Diff Lens 합의·상충·연구 공백 종합 아웃바운드 포트
- **비책임 (Does NOT Own):** 캐시 조회 및 DB 저장

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `promptVersion()`, `schemaVersion()`, `synthesize(...)`
- **불변식 (Invariants):** 실패 시 `EXTERNAL_LLM_ERROR`.
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** OutboundPort
- **선택 이유:** WireMock/테스트 대역 교체를 가능케 한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-403, NFR-05)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-POU-006`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/application/port/out/DiffSynthesisLlmPort.java`](../../../../backend/src/main/java/com/citelens/lens/application/port/out/DiffSynthesisLlmPort.java) (`28줄`, `java`)
- **Bounded Context / Layer:** `lens` / `port-out`
- **요구사항:** `FR-403`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-DOM-004`](CL-LNS-DOM-004.md) — 5축 저자 관점 분석 결과 불변 도메인 모델 (`lens/domain`, `code_import`)
- [`CL-LNS-DOM-010`](CL-LNS-DOM-010.md) — 다중 논문 5축 비교 매트릭스(Diff Lens) 불변 모델, 버전 포함 SHA-256 해시 및 ID/바이트 정제기 (`lens/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-AOU-006`](CL-LNS-AOU-006.md) — Gemini 기반 Diff Lens 종합 어댑터(월간 예산 가드·응답 1MB 상한·CircuitBreaker) (`lens/adapter-out`)
- [`CL-LNS-APP-004`](CL-LNS-APP-004.md) — 0-LLM 5축 비교 매트릭스·422 사전 검증·Single-Flight 종합 캐시·Outbox 큐잉 핸들러 (`lens/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
