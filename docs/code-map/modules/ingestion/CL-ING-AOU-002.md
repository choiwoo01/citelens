---
id: CL-ING-AOU-002
feature: ingestion
layer: adapter-out
file: backend/src/main/java/com/citelens/ingestion/adapter/out/external/OpenAlexBatchAdapter.java
reqs: [FR-102, FR-501, NFR-03, NFR-07]
pattern: AntiCorruptionAdapter
---

# CL-ING-AOU-002 — `OpenAlexBatchAdapter`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** OpenAlex 파이프 배치 조회 및 `ExternalBudgetGuardPort`(Redis Lua 일일 예산 가드) 기반 정규화 변환 어댑터.
- **비책임 (Does NOT Own):** 타 계층·타 Bounded Context의 영속성·UI·외부 프로토콜 세부 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **소스 파일:** `backend/src/main/java/com/citelens/ingestion/adapter/out/external/OpenAlexBatchAdapter.java`
- **패턴 / 계층:** `AntiCorruptionAdapter` (`ingestion` / `adapter-out`)
- **불변식:** 생성자/컴팩트 생성자 검증 및 `@citelens-*` 의존성 선언 일치 유지.
- `UriComponentsBuilder.fromUriString(...)`으로 `mailto`·`api_key`가 비공백일 때만 쿼리 파라미터를 추가하고, 공통 `User-Agent`(`resolvePoliteUserAgent()`) 헤더를 부착한다. `.encode().build().toUri()` 결과 `URI`를 전달해 파이프(`|`) 이중 인코딩을 방지한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `AntiCorruptionAdapter` 패턴으로 파일 응집도를 높이고 변경 폭발 반경(Blast Radius)을 단일 책임 파일로 격리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 하단 `AUTO-INDEX` 블록에 실제 코드 `import`, 선언 의존성, 역참조 호출자(`used_by`), 크로스스택 링크, 연관 테스트가 자동 주입된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 수정 전 `query_index.py --impact CL-ING-AOU-002`로 직·간접 영향 범위를 확인하고, 의존성 변경 시 `@citelens-depends-on`과 `index_codebase.py --sync`를 함께 수행한다.

## 6. 변경 이력 (Change Log)
- `2026-12-26`: `DailyBudgetTracker` 직접 의존을 `ExternalBudgetGuardPort` 주입으로 전환 (`ADR-004` 분산 예산 정합화)
- `2026-12-24`: 빈 `api_key`/`mailto` 쿼리 파라미터 생략 및 `User-Agent` 헤더 부착 (`UriComponentsBuilder.fromUriString`)
- `2026-12-23`: `v1.0` 핵심 기능 구현 최초 작성 (`FR-102, FR-501, NFR-03, NFR-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-AOU-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/adapter/out/external/OpenAlexBatchAdapter.java`](../../../../backend/src/main/java/com/citelens/ingestion/adapter/out/external/OpenAlexBatchAdapter.java) (`155줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `adapter-out`
- **요구사항:** `FR-102`, `FR-103`, `FR-501`, `NFR-03`, `NFR-07`, `NFR-09`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-AOU-004`](CL-ING-AOU-004.md) — OpenAlex Work JSON 전체 locations 순회·FWCI·Topics·동료심사 신호 매퍼 (`ingestion/adapter-out`, `declared`)
- [`CL-ING-AOU-017`](CL-ING-AOU-017.md) — Redirect.NEVER·수동 2홉 검증·포트 화이트리스트·Content-Length/BodySubscriber 상한 HTTP 클라이언트 (`ingestion/adapter-out`, `declared`)
- [`CL-ING-POU-001`](CL-ING-POU-001.md) — 외부 학술 API 배치 조회 반부패 계층(ACL) 포트 (`ingestion/port-out`, `code_import`)
- [`CL-ING-POU-004`](CL-ING-POU-004.md) — 외부 학술 API 중앙 토큰 버킷 Rate Limiter 포트 (`ingestion/port-out`, `code_import`)
- [`CL-ING-POU-005`](CL-ING-POU-005.md) — 외부 학술 API 일일 크레딧 예산(마이크로달러) 분산 원자 차감·하드캡 차단 포트 (`ingestion/port-out`, `code_import`)
- [`CL-PPR-DOM-011`](../paper/CL-PPR-DOM-011.md) — 외부 학술 소스에서 정규화된 논문 적재 초안 record (신뢰성 메타데이터 포함) (`paper/domain`, `code_import`)
- [`CL-SHR-CFG-003`](../shared/CL-SHR-CFG-003.md) — Gemini, 프롬프트 버전, Dry-Run, 학술 API, GROBID, 비동기 작업 설정 불변 record (`shared/config`, `code_import`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-004`](../shared/CL-SHR-DOM-004.md) — OWASP API7 SSRF 방어(화이트리스트·HTTPS·DNS 해석 후 사설/메타 IPv4·IPv6 차단) 및 안전 URL 정제기 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java)
<!-- AUTO-INDEX:END -->
