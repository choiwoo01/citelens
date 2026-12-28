---
id: CL-ING-POU-008
feature: ingestion
layer: port-out
file: backend/src/main/java/com/citelens/ingestion/application/port/out/PaperImportLookupPort.java
reqs: [FR-103]
pattern: OutboundPort
---

# CL-ING-POU-008 — 실시간 Import 멱등 조회 및 결과 요약 영속 포트

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 실시간 Import 멱등 조회 및 결과 요약 영속 포트
- **비책임 (Does NOT Own):** 외부 API 조회

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `findExistingByExternalId`, `findPaperIdByExternalIds`, `findSummaryByPaperId`
- **불변식 (Invariants):** DOI는 대소문자 무관(`lower(...)`) 인덱스 조회.
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** OutboundPort
- **선택 이유:** 멱등 중복 적재 및 불필요한 외부 API 호출을 방지한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-103)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-POU-008`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/application/port/out/PaperImportLookupPort.java`](../../../../backend/src/main/java/com/citelens/ingestion/application/port/out/PaperImportLookupPort.java) (`24줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `port-out`
- **요구사항:** `FR-103`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-DOM-006`](CL-ING-DOM-006.md) — 실시간 Paper Import 결과 요약 불변 도메인 모델 (`ingestion/domain`, `code_import`)
- [`CL-PPR-DOM-003`](../paper/CL-PPR-DOM-003.md) — 외부 학술 식별자 유형(DOI, ARXIV, OPENALEX, S2, DBLP, PMID, PMCID) 열거형 (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-019`](CL-ING-AOU-019.md) — 실시간 Paper Import 외부 식별자 대소문자 무관 조회·병합 리다이렉트 해석 및 요약 매핑 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-APP-003`](CL-ING-APP-003.md) — SSRF 검증·멱등 조회·OpenAlex/arXiv 단건 수집·식별자 일치 검증·보강·임베딩 생성 핸들러 (`ingestion/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
