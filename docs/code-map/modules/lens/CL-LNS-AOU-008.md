---
id: CL-LNS-AOU-008
feature: lens
layer: adapter-out
file: backend/src/main/java/com/citelens/lens/adapter/out/external/GeminiAuthorTrajectoryAdapter.java
reqs: [FR-404, NFR-03, NFR-05]
pattern: ExternalLlmAdapter
---

# CL-LNS-AOU-008 — Gemini `generateContent`(`author-trajectory-v1.0.json`, `<5K 토큰` 상한) 기반 저자 관점 진화 궤적 어댑터

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** Gemini `generateContent`(`author-trajectory-v1.0.json`, `<5K 토큰` 상한) 기반 저자 관점 진화 궤적 어댑터
- **비책임 (Does NOT Own):** PDF/GROBID 재파싱 및 영속 저장

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `promptVersion()`, `schemaVersion()`, `generate(...)`
- **불변식 (Invariants):** 저장된 `paper_lenses` JSONB만 입력으로 사용, 최대 16,000자 절삭, CircuitBreaker 보호.
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** ExternalLlmAdapter + CircuitBreaker
- **선택 이유:** M-04 비용 상한을 어댑터 경계에서 물리적으로 강제한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-404, NFR-03, NFR-05)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-AOU-008`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/adapter/out/external/GeminiAuthorTrajectoryAdapter.java`](../../../../backend/src/main/java/com/citelens/lens/adapter/out/external/GeminiAuthorTrajectoryAdapter.java) (`247줄`, `java`)
- **Bounded Context / Layer:** `lens` / `adapter-out`
- **요구사항:** `FR-404`, `NFR-03`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-DOM-001`](CL-LNS-DOM-001.md) — 단일 논문 저자 관점 5축 코드 열거형 (`lens/domain`, `code_import`)
- [`CL-LNS-DOM-004`](CL-LNS-DOM-004.md) — 5축 저자 관점 분석 결과 불변 도메인 모델 (`lens/domain`, `code_import`)
- [`CL-LNS-DOM-011`](CL-LNS-DOM-011.md) — 저자 관점 진화 궤적(AUTHOR_TRAJECTORY) 불변 도메인 모델 및 지문 계산기 (`lens/domain`, `code_import`)
- [`CL-LNS-POU-007`](CL-LNS-POU-007.md) — 저자 프로필·대표 분석 논문(2~6편)·궤적 영속 아웃바운드 포트 (`lens/port-out`, `declared`)
- [`CL-LNS-POU-008`](CL-LNS-POU-008.md) — 외부 LLM(Gemini) 저자 관점 진화 궤적 추출 아웃바운드 포트 (`lens/port-out`, `code_import`)
- [`CL-LNS-POU-010`](CL-LNS-POU-010.md) — Gemini 월간 LLM 비용 예산(마이크로달러) 분산 원자 차감·하드캡 차단 포트 (`lens/port-out`, `code_import`)
- [`CL-SHR-CFG-003`](../shared/CL-SHR-CFG-003.md) — Gemini, 프롬프트 버전, Dry-Run, 학술 API, GROBID, 비동기 작업 설정 불변 record (`shared/config`, `code_import`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
