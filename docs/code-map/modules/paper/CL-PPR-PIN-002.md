---
id: CL-PPR-PIN-002
feature: paper
layer: port-in
file: backend/src/main/java/com/citelens/paper/application/port/in/BackfillPaperEmbeddingsUseCase.java
reqs: [FR-101, NFR-01, NFR-03]
pattern: InboundPort
---

# CL-PPR-PIN-002 — BackfillPaperEmbeddingsUseCase

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 임베딩 벡터가 비어 있는 논문들을 지정 상한(`limit`)만큼 백필하는 유스케이스 계약을 정의한다.
- **비책임 (Does NOT Own):** 외부 임베딩 API 호출, DB 쿼리, 권한 토글 검증은 핸들러 및 어댑터에 위임한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드:** `execute(int limit)` → `Result(scanned, embedded, failed, remainingWithoutEmbedding, modelName, elapsedMillis)`
- **불변식 (Invariants):** `limit` 범위 검증(`1..500`)은 구현 핸들러에서 수행한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** Inbound UseCase Port + Result `record`
- **선택 이유:** 1 UseCase = 1 Handler 원칙에 맞춰 컨트롤러가 구체 서비스 구현체에 의존하지 않도록 경계를 분리한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `PaperEmbeddingAdminController`(`CL-PPR-AIN-003`)가 호출하고 `BackfillPaperEmbeddingsHandler`(`CL-PPR-APP-002`)가 구현한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `Result` 필드 변경 시 `openapi.yaml` 응답 스키마와 `scripts/backfill-embeddings.sh` 종료 조건을 함께 확인한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: 최초 작성 (`FR-101` 실논문 하이브리드 검색 백필)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-PIN-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/application/port/in/BackfillPaperEmbeddingsUseCase.java`](../../../../backend/src/main/java/com/citelens/paper/application/port/in/BackfillPaperEmbeddingsUseCase.java) (`24줄`, `java`)
- **Bounded Context / Layer:** `paper` / `port-in`
- **요구사항:** `FR-101`, `NFR-01`, `NFR-03`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-PPR-AIN-003`](CL-PPR-AIN-003.md) — 미생성 논문 pgvector 임베딩 배치 백필 수동 트리거 REST 컨트롤러 (`paper/adapter-in`)
- [`CL-PPR-APP-002`](CL-PPR-APP-002.md) — 트랜잭션 외부에서 Gemini Embedding 2로 미생성 논문 벡터를 백필·저장하는 핸들러 (`paper/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
