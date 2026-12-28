---
id: CL-PPR-PIN-004
feature: paper
layer: port-in
file: backend/src/main/java/com/citelens/paper/application/port/in/EmbedSinglePaperUseCase.java
reqs: [FR-103, NFR-01]
pattern: InboundPort
---

# CL-PPR-PIN-004 — 단일 논문 미생성 pgvector 임베딩 생성 인바운드 포트(타 Feature 공개 경계)

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 단일 논문 미생성 pgvector 임베딩 생성 인바운드 포트(타 Feature 공개 경계)
- **비책임 (Does NOT Own):** 다건 배치 백필(BackfillPaperEmbeddingsUseCase 담당)

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `boolean embedIfMissing(PaperId paperId)`
- **불변식 (Invariants):** 이미 임베딩이 존재하거나 외부 임베딩 생성 실패 시 예외 대신 `false` 반환.
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** InboundPort (Hexagonal Cross-Feature Boundary)
- **선택 이유:** `ingestion` Feature가 `paper.application.port.out` 내부에 직접 접근하지 않고 공개 `port.in` 경계만 호출하도록 ArchUnit 규율을 유지한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-103, NFR-01)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-PIN-004`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/application/port/in/EmbedSinglePaperUseCase.java`](../../../../backend/src/main/java/com/citelens/paper/application/port/in/EmbedSinglePaperUseCase.java) (`17줄`, `java`)
- **Bounded Context / Layer:** `paper` / `port-in`
- **요구사항:** `FR-103`, `NFR-01`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-APP-003`](../ingestion/CL-ING-APP-003.md) — SSRF 검증·멱등 조회·OpenAlex/arXiv 단건 수집·식별자 일치 검증·보강·임베딩 생성 핸들러 (`ingestion/application`)
- [`CL-PPR-APP-004`](CL-PPR-APP-004.md) — 트랜잭션 외부에서 단일 논문 pgvector 임베딩을 생성·저장하는 핸들러 (`paper/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
