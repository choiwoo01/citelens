---
id: CL-ING-APP-003
feature: ingestion
layer: application
file: backend/src/main/java/com/citelens/ingestion/application/service/ImportPaperByIdentifierHandler.java
reqs: [FR-103, NFR-01, NFR-09]
pattern: UseCaseHandler
---

# CL-ING-APP-003 — SSRF 검증·멱등 조회·OpenAlex/arXiv 단건 수집·보강·단일 임베딩 생성 핸들러

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** SSRF 검증·멱등 조회·OpenAlex/arXiv 단건 수집·보강·단일 임베딩 생성 핸들러
- **비책임 (Does NOT Own):** HTTP 응답 코드 매핑 및 SQL 상세

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `ImportedPaperSummary execute(Command command)`
- **불변식 (Invariants):** `@Transactional` 미선언, `EXCLUDED_NOISE` `422`, 외부 미발견 `404`, 임베딩 생성은 `EmbedSinglePaperUseCase` 공개 포트 호출.
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** 1-UseCase-1-Handler
- **선택 이유:** 외부 네트워크 I/O와 DB 트랜잭션을 완전히 분리하고 Hexagonal 크로스 Feature 경계를 준수한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-103, NFR-01, NFR-09)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-APP-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/application/service/ImportPaperByIdentifierHandler.java`](../../../../backend/src/main/java/com/citelens/ingestion/application/service/ImportPaperByIdentifierHandler.java) (`159줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `application`
- **요구사항:** `FR-103`, `NFR-01`, `NFR-09`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-DOM-005`](CL-ING-DOM-005.md) — 실시간 Paper Import 입력 식별자(DOI·arXiv·OpenAlex·허용 HTTPS URL) 정규화 및 SSRF 선행 검증기 (`ingestion/domain`, `code_import`)
- [`CL-ING-DOM-006`](CL-ING-DOM-006.md) — 실시간 Paper Import 결과 요약 불변 도메인 모델 (`ingestion/domain`, `code_import`)
- [`CL-ING-PIN-003`](CL-ING-PIN-003.md) — 사용자 주도 실시간 DOI/arXiv/OpenAlex 논문 Import 유스케이스 인바운드 포트 (`ingestion/port-in`, `code_import`)
- [`CL-ING-POU-001`](CL-ING-POU-001.md) — 외부 학술 API 배치 조회 반부패 계층(ACL) 포트 (`ingestion/port-out`, `code_import`)
- [`CL-ING-POU-002`](CL-ING-POU-002.md) — JDBC Batch 멱등 Upsert 영속화 포트 (`ingestion/port-out`, `code_import`)
- [`CL-ING-POU-003`](CL-ING-POU-003.md) — Hub-and-Spoke 분야별·신뢰성 보강(Enrichment) 어댑터 전략 포트 (`ingestion/port-out`, `code_import`)
- [`CL-ING-POU-008`](CL-ING-POU-008.md) — 실시간 Import 멱등 조회 및 결과 요약 영속 포트 (`ingestion/port-out`, `code_import`)
- [`CL-ING-POU-009`](CL-ING-POU-009.md) — OpenAlex 미색인 arXiv 논문 폴백 조회 반부패(ACL) 포트 (`ingestion/port-out`, `code_import`)
- [`CL-PPR-DOM-003`](../paper/CL-PPR-DOM-003.md) — 외부 학술 식별자 유형(DOI, ARXIV, OPENALEX, S2, DBLP, PMID, PMCID) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-011`](../paper/CL-PPR-DOM-011.md) — 외부 학술 소스에서 정규화된 논문 적재 초안 record (신뢰성 메타데이터 포함) (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-014`](../paper/CL-PPR-DOM-014.md) — 동료심사 및 사후 철회 신뢰성 등급 상태 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-PIN-004`](../paper/CL-PPR-PIN-004.md) — 단일 논문 미생성 pgvector 임베딩 생성 인바운드 포트(타 Feature 공개 경계) (`paper/port-in`, `code_import`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-004`](../shared/CL-SHR-DOM-004.md) — OWASP API7 SSRF 방어(화이트리스트·HTTPS·DNS 해석 후 사설/메타 IPv4·IPv6 차단) 및 안전 URL 정제기 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
