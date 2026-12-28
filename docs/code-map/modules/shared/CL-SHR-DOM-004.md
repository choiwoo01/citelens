---
id: CL-SHR-DOM-004
feature: shared
layer: domain
file: backend/src/main/java/com/citelens/shared/domain/SsrfUrlPolicy.java
reqs: [FR-103, NFR-09]
pattern: SecurityPolicy
---

# CL-SHR-DOM-004 — OWASP API7 SSRF 방어(화이트리스트·HTTPS·DNS 해석 후 사설/메타 IPv4·IPv6 차단) 및 안전 표시용 HTTP(S) URL 정제기

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** OWASP API7 SSRF 방어(화이트리스트·HTTPS·DNS 해석 후 사설/메타 IPv4·IPv6 차단) 및 안전 표시용 HTTP(S) URL 정제기
- **비책임 (Does NOT Own):** 외부 HTTP 전송 자체(SsrfSafeHttpClient 담당)

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `validateExternalHttpsUri`, `validateWithCustomAllowlist`, `parseStrictUri`, `isBlockedAddress`, `sanitizeDisplayHttpUrl`
- **불변식 (Invariants):** 비허용 스킴/포트/userinfo/제어문자/역슬래시/IP 리터럴/CGNAT/루프백/사설/링크로컬/메타데이터(`169.254.169.254`)/IPv4-mapped IPv6(`::ffff:...`) 차단. 오류 메시지에 내부 IP 비노출.
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** SecurityPolicy (Pure Java 21)
- **선택 이유:** 도메인 계층에서 외부 의존성 없이 결정론적 DNS 검증을 주입(`DnsResolver`)하여 단위 테스트와 전 어댑터 재사용을 보장한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-103, NFR-09)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-DOM-004`
- **소스 파일:** [`backend/src/main/java/com/citelens/shared/domain/SsrfUrlPolicy.java`](../../../../backend/src/main/java/com/citelens/shared/domain/SsrfUrlPolicy.java) (`206줄`, `java`)
- **Bounded Context / Layer:** `shared` / `domain`
- **요구사항:** `FR-103`, `NFR-09`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-DOM-002`](CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `declared`)
- [`CL-SHR-DOM-003`](CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-002`](../ingestion/CL-ING-AOU-002.md) — OpenAlex 파이프 배치 조회 및 SSRF/크기 상한/중앙 Rate Limit·예산 가드 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-003`](../ingestion/CL-ING-AOU-003.md) — arXiv Atom XML 조회 어댑터(SSRF 안전 클라이언트·5MB 상한·중앙 Rate Limiter 3.1초·Bulkhead) (`ingestion/adapter-out`)
- [`CL-ING-AOU-017`](../ingestion/CL-ING-AOU-017.md) — Redirect.NEVER·수동 2홉 검증·포트 화이트리스트·Content-Length/BodySubscriber 상한 HTTP 클라이언트 (`ingestion/adapter-out`)
- [`CL-ING-APP-003`](../ingestion/CL-ING-APP-003.md) — SSRF 검증·멱등 조회·OpenAlex/arXiv 단건 수집·식별자 일치 검증·보강·임베딩 생성 핸들러 (`ingestion/application`)
- [`CL-ING-CFG-001`](../ingestion/CL-ING-CFG-001.md) — 학술 API RestClient, 공유 S2 CircuitBreaker/Bulkhead, 일일 예산 추적기 및 seed-60-papers.json 빈 등록 (`ingestion/config`)
- [`CL-ING-DOM-005`](../ingestion/CL-ING-DOM-005.md) — 실시간 Paper Import 입력 식별자(DOI·arXiv·OpenAlex·허용 HTTPS URL) 정규화 및 SSRF 선행 검증기 (`ingestion/domain`)
- [`CL-LNS-APP-003`](../lens/CL-LNS-APP-003.md) — OA 정책 판정·본문 파싱(JATS/GROBID)·원문 검증(>=0.90)·단일 축 1회 재시도 핸들러 (`lens/application`)
- [`CL-LNS-DOM-004`](../lens/CL-LNS-DOM-004.md) — 5축 저자 관점 분석 결과 불변 도메인 모델 (`lens/domain`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/shared/domain/SsrfUrlPolicyUnitTest.java`](../../../../backend/src/test/java/com/citelens/shared/domain/SsrfUrlPolicyUnitTest.java)
<!-- AUTO-INDEX:END -->
