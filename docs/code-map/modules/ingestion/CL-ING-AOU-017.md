---
id: CL-ING-AOU-017
feature: ingestion
layer: adapter-out
file: backend/src/main/java/com/citelens/ingestion/adapter/out/external/SsrfSafeHttpClient.java
reqs: [FR-103, NFR-09]
pattern: SecurityHttpClient
---

# CL-ING-AOU-017 — `Redirect.NEVER`·수동 최대 2홉 검증·DNS 사설/메타 IP 차단·5MB/25MB 응답 바이트 상한 HTTP 클라이언트

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `Redirect.NEVER`·수동 최대 2홉 검증·DNS 사설/메타 IP 차단·5MB/25MB 응답 바이트 상한 HTTP 클라이언트
- **비책임 (Does NOT Own):** 식별자 파싱 및 DB 영속화

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `fetchExternalBytes`, `fetchWithPolicy`
- **불변식 (Invariants):** 초기 URL과 모든 리다이렉트 홉(<=2)을 요청 전송 전에 DNS 포함 재검증하고, 스트림 읽기 중 `maxBytes` 초과 시 즉시 중단.
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** SecurityHttpClient
- **선택 이유:** OWASP API7(SSRF) 및 대용량 응답 메모리 고갈 공격을 원천 차단한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-103, NFR-09)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-AOU-017`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/adapter/out/external/SsrfSafeHttpClient.java`](../../../../backend/src/main/java/com/citelens/ingestion/adapter/out/external/SsrfSafeHttpClient.java) (`249줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `adapter-out`
- **요구사항:** `FR-103`, `NFR-09`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-004`](../shared/CL-SHR-DOM-004.md) — OWASP API7 SSRF 방어(화이트리스트·HTTPS·DNS 해석 후 사설/메타 IPv4·IPv6 차단) 및 안전 URL 정제기 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-002`](CL-ING-AOU-002.md) — OpenAlex 파이프 배치 조회 및 SSRF/크기 상한/중앙 Rate Limit·예산 가드 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-003`](CL-ING-AOU-003.md) — arXiv Atom XML 조회 어댑터(SSRF 안전 클라이언트·5MB 상한·중앙 Rate Limiter 3.1초·Bulkhead) (`ingestion/adapter-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/PaperImportAndSsrfIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/PaperImportAndSsrfIntegrationTest.java)
<!-- AUTO-INDEX:END -->
