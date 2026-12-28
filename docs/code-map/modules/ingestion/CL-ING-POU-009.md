---
id: CL-ING-POU-009
feature: ingestion
layer: port-out
file: backend/src/main/java/com/citelens/ingestion/application/port/out/ArxivFallbackSourcePort.java
reqs: [FR-103]
pattern: OutboundPort
---

# CL-ING-POU-009 — OpenAlex 미색인 arXiv 논문 Atom XML 폴백 조회 반부패(ACL) 포트

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** OpenAlex 미색인 arXiv 논문 Atom XML 폴백 조회 반부패(ACL) 포트
- **비책임 (Does NOT Own):** Atom XML 파싱 세부사항 및 Rate Limit 구현

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `Optional<NormalizedPaperDraft> fetchDraftByArxivId(String rawArxivId)`
- **불변식 (Invariants):** OpenAlex 단건 미발견 시에만 보조 호출.
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** OutboundPort
- **선택 이유:** `application` 계층이 `adapter` 구현체(`ArxivMetadataAdapter`)에 직접 의존하는 위반을 해소한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-103)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-POU-009`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/application/port/out/ArxivFallbackSourcePort.java`](../../../../backend/src/main/java/com/citelens/ingestion/application/port/out/ArxivFallbackSourcePort.java) (`18줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `port-out`
- **요구사항:** `FR-103`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-011`](../paper/CL-PPR-DOM-011.md) — 외부 학술 소스에서 정규화된 논문 적재 초안 record (신뢰성 메타데이터 포함) (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-003`](CL-ING-AOU-003.md) — arXiv Atom XML 조회 어댑터(SSRF 안전 클라이언트·5MB 상한·중앙 Rate Limiter 3.1초·Bulkhead) (`ingestion/adapter-out`)
- [`CL-ING-APP-003`](CL-ING-APP-003.md) — SSRF 검증·멱등 조회·OpenAlex/arXiv 단건 수집·식별자 일치 검증·보강·임베딩 생성 핸들러 (`ingestion/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
