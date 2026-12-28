---
id: CL-ING-DOM-006
feature: ingestion
layer: domain
file: backend/src/main/java/com/citelens/ingestion/domain/ImportedPaperSummary.java
reqs: [FR-103]
pattern: ReadModelRecord
---

# CL-ING-DOM-006 — 실시간 Paper Import 결과 요약 불변 도메인 모델

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 실시간 Paper Import 결과 요약 불변 도메인 모델
- **비책임 (Does NOT Own):** 영속 저장 및 HTTP 직렬화

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `ImportedPaperSummary`, `withCreatedAndEmbedding`, `withIdentifier`
- **불변식 (Invariants):** 불변 `record` 복사 메서드로 상태 갱신.
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** ReadModelRecord
- **선택 이유:** API DTO와 유스케이스 간 결합을 분리한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-103)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-DOM-006`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/domain/ImportedPaperSummary.java`](../../../../backend/src/main/java/com/citelens/ingestion/domain/ImportedPaperSummary.java) (`46줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `domain`
- **요구사항:** `FR-103`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-004`](../paper/CL-PPR-DOM-004.md) — 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-012`](../paper/CL-PPR-DOM-012.md) — 연구 분야 프로파일(CS_AI, BIOMED_HEALTH, GENERAL) 열거형 및 OpenAlex 매핑 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-013`](../paper/CL-PPR-DOM-013.md) — 학술 문서 유형(연구 논문, 메인 학회, 서베이, 워크숍, 프리프린트, 노이즈) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-014`](../paper/CL-PPR-DOM-014.md) — 동료심사 및 사후 철회 신뢰성 등급 상태 열거형 (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AIN-004`](CL-ING-AIN-004.md) — 실시간 Paper Import REST 응답 불변 record DTO (`ingestion/adapter-in`)
- [`CL-ING-AIN-005`](CL-ING-AIN-005.md) — 사용자 주도 실시간 DOI/arXiv/OpenAlex 논문 Import REST 컨트롤러(201/200) (`ingestion/adapter-in`)
- [`CL-ING-AOU-019`](CL-ING-AOU-019.md) — 실시간 Paper Import 외부 식별자 대소문자 무관 조회·병합 리다이렉트 해석 및 요약 매핑 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-APP-003`](CL-ING-APP-003.md) — SSRF 검증·멱등 조회·OpenAlex/arXiv 단건 수집·식별자 일치 검증·보강·임베딩 생성 핸들러 (`ingestion/application`)
- [`CL-ING-PIN-003`](CL-ING-PIN-003.md) — 사용자 주도 실시간 DOI/arXiv/OpenAlex 논문 Import 유스케이스 인바운드 포트 (`ingestion/port-in`)
- [`CL-ING-POU-008`](CL-ING-POU-008.md) — 실시간 Import 멱등 조회 및 결과 요약 영속 포트 (`ingestion/port-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
