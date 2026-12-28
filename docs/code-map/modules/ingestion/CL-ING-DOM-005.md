---
id: CL-ING-DOM-005
feature: ingestion
layer: domain
file: backend/src/main/java/com/citelens/ingestion/domain/PaperImportIdentifier.java
reqs: [FR-103, NFR-09]
pattern: ValueObject
---

# CL-ING-DOM-005 — 실시간 Paper Import 입력 식별자(DOI·arXiv·OpenAlex·허용 HTTPS URL) 정규화 및 SSRF 선행 검증기

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 실시간 Paper Import 입력 식별자(DOI·arXiv·OpenAlex·허용 HTTPS URL) 정규화 및 SSRF 선행 검증기
- **비책임 (Does NOT Own):** 외부 HTTP 호출 및 DB 조회

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `PaperImportIdentifier.parse(rawInput, dnsResolver)`
- **불변식 (Invariants):** URL 입력은 `SsrfUrlPolicy.validateExternalHttpsUri` 통과 필수(실패 시 `422 SSRF_BLOCKED`). `10.48550/arXiv.*` DOI는 `ARXIV`로 승격 정규화.
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** ValueObject (Pure Java 21)
- **선택 이유:** 유입 경계 첫 줄에서 SSRF 공격 표면과 비정상 형식을 차단한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-103, NFR-09)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-DOM-005`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/domain/PaperImportIdentifier.java`](../../../../backend/src/main/java/com/citelens/ingestion/domain/PaperImportIdentifier.java) (`173줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `domain`
- **요구사항:** `FR-103`, `NFR-09`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-001`](../paper/CL-PPR-DOM-001.md) — DOI 정규화 및 10.48550/arxiv.* 프리프린트 강등 식별 값 객체 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-002`](../paper/CL-PPR-DOM-002.md) — arXiv ID 정규화 및 버전 접미사(vN) 분리 값 객체 (`paper/domain`, `code_import`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-004`](../shared/CL-SHR-DOM-004.md) — OWASP API7 SSRF 방어(화이트리스트·HTTPS·DNS 해석 후 사설/메타 IPv4·IPv6 차단) 및 안전 URL 정제기 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-APP-003`](CL-ING-APP-003.md) — SSRF 검증·멱등 조회·OpenAlex/arXiv 단건 수집·식별자 일치 검증·보강·임베딩 생성 핸들러 (`ingestion/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
