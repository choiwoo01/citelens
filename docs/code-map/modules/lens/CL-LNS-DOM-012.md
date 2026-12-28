---
id: CL-LNS-DOM-012
feature: lens
layer: domain
file: backend/src/main/java/com/citelens/lens/domain/AuthorTrajectoryVerifier.java
reqs: [FR-404, NFR-04, NFR-07]
pattern: VerificationPolicy
---

# CL-LNS-DOM-012 — 저자 관점 진화 궤적의 `(fromPaperId, toPaperId)` 및 `(paperId, sentenceId)` 원문 인용구 결정론적 검증기

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 저자 관점 진화 궤적의 `(fromPaperId, toPaperId)` 및 `(paperId, sentenceId)` 원문 인용구 결정론적 검증기
- **비책임 (Does NOT Own):** 외부 LLM 호출 또는 본문 PDF 재파싱

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `AuthorTrajectory.TrajectoryView verify(raw, storedLensesByPaper)`
- **불변식 (Invariants):** 존재하지 않는 논문 ID·동일 논문 쌍·미매칭 문장 ID를 제거하고, 유효 근거가 0건인 변화는 `OMITTED_UNVERIFIED`로 강등하며 인용구는 DB 저장 원문으로 치환한다.
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** VerificationPolicy (Pure Java 21)
- **선택 이유:** LLM의 허위 문장 ID/변조 인용구 유입을 저장 전에 100% 차단한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-404, NFR-04, NFR-07)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-DOM-012`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/domain/AuthorTrajectoryVerifier.java`](../../../../backend/src/main/java/com/citelens/lens/domain/AuthorTrajectoryVerifier.java) (`189줄`, `java`)
- **Bounded Context / Layer:** `lens` / `domain`
- **요구사항:** `FR-404`, `NFR-04`, `NFR-07`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-DOM-001`](CL-LNS-DOM-001.md) — 단일 논문 저자 관점 5축 코드 열거형 (`lens/domain`, `declared`)
- [`CL-LNS-DOM-004`](CL-LNS-DOM-004.md) — 5축 저자 관점 분석 결과 불변 도메인 모델 (`lens/domain`, `declared`)
- [`CL-LNS-DOM-011`](CL-LNS-DOM-011.md) — 저자 관점 진화 궤적(AUTHOR_TRAJECTORY) 불변 도메인 모델 및 지문 계산기 (`lens/domain`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-APP-007`](CL-LNS-APP-007.md) — 저자 대표 분석 논문(2~6편) 기반 관점 진화 궤적 Single-Flight 생성·지문 캐시·검증 핸들러 (`lens/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
