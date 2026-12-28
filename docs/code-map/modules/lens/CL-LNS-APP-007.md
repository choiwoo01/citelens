---
id: CL-LNS-APP-007
feature: lens
layer: application
file: backend/src/main/java/com/citelens/lens/application/service/GenerateAuthorTrajectoryHandler.java
reqs: [FR-404, NFR-04, NFR-05]
pattern: UseCaseHandler
---

# CL-LNS-APP-007 — 저자 대표 분석 논문(2~6편) 기반 관점 진화 궤적 생성·지문 캐시 재사용·원문 검증·저장 핸들러

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 저자 대표 분석 논문(2~6편) 기반 관점 진화 궤적 생성·지문 캐시 재사용·원문 검증·저장 핸들러
- **비책임 (Does NOT Own):** HTTP 매핑 및 본문 재파싱

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `TrajectoryView execute(String rawAuthorId, boolean forceRefresh)`
- **불변식 (Invariants):** 지문 일치 시 LLM 0회 반환, 외부 호출은 트랜잭션 밖 실행, `AuthorTrajectoryVerifier` 통과 결과만 영속.
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** 1-UseCase-1-Handler
- **선택 이유:** 비용 절감(지문 캐시)과 환각 방어(결정론적 검증)를 단일 파이프라인으로 조립한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-404, NFR-04, NFR-05)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-APP-007`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/application/service/GenerateAuthorTrajectoryHandler.java`](../../../../backend/src/main/java/com/citelens/lens/application/service/GenerateAuthorTrajectoryHandler.java) (`130줄`, `java`)
- **Bounded Context / Layer:** `lens` / `application`
- **요구사항:** `FR-404`, `NFR-04`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-DOM-004`](CL-LNS-DOM-004.md) — 5축 저자 관점 분석 결과 불변 도메인 모델 (`lens/domain`, `code_import`)
- [`CL-LNS-DOM-011`](CL-LNS-DOM-011.md) — 저자 관점 진화 궤적(AUTHOR_TRAJECTORY) 불변 도메인 모델 및 지문 계산기 (`lens/domain`, `code_import`)
- [`CL-LNS-DOM-012`](CL-LNS-DOM-012.md) — 저자 관점 진화 궤적의 논문 쌍·연대순·축·문장 ID((paperId, sentenceId)) 및 UTF-8 바이트 상한 검증기 (`lens/domain`, `code_import`)
- [`CL-LNS-PIN-007`](CL-LNS-PIN-007.md) — 저자 관점 진화 궤적 생성·검증·영속 유스케이스 인바운드 포트 (`lens/port-in`, `code_import`)
- [`CL-LNS-POU-007`](CL-LNS-POU-007.md) — 저자 프로필·대표 분석 논문(2~6편)·궤적 영속 아웃바운드 포트 (`lens/port-out`, `code_import`)
- [`CL-LNS-POU-008`](CL-LNS-POU-008.md) — 외부 LLM(Gemini) 저자 관점 진화 궤적 추출 아웃바운드 포트 (`lens/port-out`, `code_import`)
- [`CL-LNS-POU-009`](CL-LNS-POU-009.md) — Diff Lens·저자 궤적 캐시 스탬피드 방지용 UUID 토큰 기반 분산 Single-Flight 락 포트 (`lens/port-out`, `code_import`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
