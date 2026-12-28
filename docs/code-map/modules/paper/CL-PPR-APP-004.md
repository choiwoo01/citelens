---
id: CL-PPR-APP-004
feature: paper
layer: application
file: backend/src/main/java/com/citelens/paper/application/service/EmbedSinglePaperHandler.java
reqs: [FR-103, NFR-01, NFR-05]
pattern: UseCaseHandler
---

# CL-PPR-APP-004 — 트랜잭션 외부에서 단일 논문의 미생성 768차원 임베딩을 Gemini Embedding 2로 생성·저장하는 핸들러

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 트랜잭션 외부에서 단일 논문의 미생성 768차원 임베딩을 Gemini Embedding 2로 생성·저장하는 핸들러
- **비책임 (Does NOT Own):** 배치 백필 오케스트레이션 또는 검색 쿼리 처리

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `boolean embedIfMissing(PaperId paperId)`
- **불변식 (Invariants):** `@Transactional` 미선언으로 외부 Gemini I/O 중 DB 커넥션 점유 0건.
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** 1-UseCase-1-Handler
- **선택 이유:** 실시간 Import 경로(`FR-103`)에서 임베딩 실패가 논문 적재 성공을 롤백시키지 않도록 격리한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-103, NFR-01, NFR-05)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-APP-004`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/application/service/EmbedSinglePaperHandler.java`](../../../../backend/src/main/java/com/citelens/paper/application/service/EmbedSinglePaperHandler.java) (`62줄`, `java`)
- **Bounded Context / Layer:** `paper` / `application`
- **요구사항:** `FR-103`, `NFR-01`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-019`](CL-PPR-DOM-019.md) — 768차원 L2 정규화 임베딩 벡터 불변 값 객체 및 pgvector 리터럴 변환기 (`paper/domain`, `code_import`)
- [`CL-PPR-PIN-004`](CL-PPR-PIN-004.md) — 단일 논문 미생성 pgvector 임베딩 생성 인바운드 포트(타 Feature 공개 경계) (`paper/port-in`, `code_import`)
- [`CL-PPR-POU-002`](CL-PPR-POU-002.md) — 질의·문서 텍스트를 768차원 임베딩 벡터로 변환하는 아웃바운드 포트 (`paper/port-out`, `code_import`)
- [`CL-PPR-POU-003`](CL-PPR-POU-003.md) — pgvector 코사인 유사도 Top-K 조회 및 임베딩 저장 아웃바운드 포트 (`paper/port-out`, `code_import`)
- [`CL-SHR-CFG-003`](../shared/CL-SHR-CFG-003.md) — Gemini, 프롬프트 버전, Dry-Run, 학술 API, GROBID, 비동기 작업 설정 불변 record (`shared/config`, `code_import`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
