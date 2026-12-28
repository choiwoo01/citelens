---
id: CL-ING-AIN-005
feature: ingestion
layer: adapter-in
file: backend/src/main/java/com/citelens/ingestion/adapter/in/web/PaperImportController.java
reqs: [FR-103, NFR-09]
pattern: RestController
---

# CL-ING-AIN-005 — `POST /api/v1/papers/import` 실시간 논문 유입 REST 컨트롤러(`201`/`200`)

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `POST /api/v1/papers/import` 실시간 논문 유입 REST 컨트롤러(`201`/`200`)
- **비책임 (Does NOT Own):** SSRF 검증 상세 및 외부 호출

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `POST /api/v1/papers/import`
- **불변식 (Invariants):** 신규 생성 `201 Created`, 기존 논문 멱등 반환 `200 OK`.
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** RestController
- **선택 이유:** 얇은 위임 컨트롤러 원칙 준수.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-103, NFR-09)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-AIN-005`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/adapter/in/web/PaperImportController.java`](../../../../backend/src/main/java/com/citelens/ingestion/adapter/in/web/PaperImportController.java) (`46줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `adapter-in`
- **요구사항:** `FR-103`, `NFR-09`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-AIN-004`](CL-ING-AIN-004.md) — 실시간 Paper Import REST 응답 불변 record DTO (`ingestion/adapter-in`, `declared`)
- [`CL-ING-DOM-006`](CL-ING-DOM-006.md) — 실시간 Paper Import 결과 요약 불변 도메인 모델 (`ingestion/domain`, `code_import`)
- [`CL-ING-PIN-003`](CL-ING-PIN-003.md) — 사용자 주도 실시간 DOI/arXiv/OpenAlex 논문 Import 유스케이스 인바운드 포트 (`ingestion/port-in`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-ING-API-001`](CL-ING-API-001.md) — 공유 엔드포인트 `POST /api/v1/papers/import` (`ingestion/api`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
