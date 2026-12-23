---
id: CL-PPR-APP-002
feature: paper
layer: application
file: backend/src/main/java/com/citelens/paper/application/service/BackfillPaperEmbeddingsHandler.java
reqs: [FR-101, NFR-01, NFR-03, NFR-05]
pattern: UseCaseHandler
---

# CL-PPR-APP-002 — BackfillPaperEmbeddingsHandler

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 임베딩 미생성 논문을 `limit`만큼 조회해 트랜잭션 외부에서 `TextEmbeddingPort.embedDocument`를 호출하고 결과를 `PaperVectorSearchPort.saveEmbedding`으로 저장한다.
- **비책임 (Does NOT Own):** HTTP 요청/응답 매핑, `MANUAL_INGESTION_ENABLED` 권한 검증, 서킷 브레이커 정책은 컨트롤러와 외부 어댑터에 위임한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드:** `execute(int limit)` (단일 공개 메서드)
- **불변식 (Invariants):** `1 <= limit <= 500`. 외부 HTTP I/O 동안 DB 커넥션을 점유하지 않도록 클래스/메서드에 `@Transactional`을 선언하지 않는다.
- **실패 / 예외 정책:** 범위 위반 시 `DomainException(INVALID_REQUEST)`, 단건 임베딩 실패 시 전체 배치를 중단하지 않고 `failed` 카운트만 증가시킨다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** 1-UseCase-1-Handler + Non-Transactional External Orchestration
- **선택 이유:** `HikariCP` 커넥션 고갈을 방지하고 부분 실패 내성을 보장한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `PaperEmbeddingAdminController`(`CL-PPR-AIN-003`)에서 호출되며, `PaperVectorSearchPort`(`CL-PPR-POU-003`), `TextEmbeddingPort`(`CL-PPR-POU-002`), `CiteLensRuntimeProperties`(`CL-SHR-CFG-003`), `Clock`을 합성한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 절대 `@Transactional`을 추가하지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: 최초 작성 (`FR-101` 실논문 임베딩 백필)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-APP-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/application/service/BackfillPaperEmbeddingsHandler.java`](../../../../backend/src/main/java/com/citelens/paper/application/service/BackfillPaperEmbeddingsHandler.java) (`84줄`, `java`)
- **Bounded Context / Layer:** `paper` / `application`
- **요구사항:** `FR-101`, `NFR-01`, `NFR-03`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-019`](CL-PPR-DOM-019.md) — 768차원 L2 정규화 임베딩 벡터 불변 값 객체 및 pgvector 리터럴 변환기 (`paper/domain`, `code_import`)
- [`CL-PPR-PIN-002`](CL-PPR-PIN-002.md) — 미생성 논문 pgvector 임베딩 배치 백필 유스케이스 인바운드 포트 (`paper/port-in`, `code_import`)
- [`CL-PPR-POU-002`](CL-PPR-POU-002.md) — 질의·문서 텍스트를 768차원 임베딩 벡터로 변환하는 아웃바운드 포트 (`paper/port-out`, `code_import`)
- [`CL-PPR-POU-003`](CL-PPR-POU-003.md) — pgvector 코사인 유사도 Top-K 조회 및 임베딩 저장 아웃바운드 포트 (`paper/port-out`, `code_import`)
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
