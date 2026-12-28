---
id: CL-ING-AOU-003
feature: ingestion
layer: adapter-out
file: backend/src/main/java/com/citelens/ingestion/adapter/out/external/ArxivMetadataAdapter.java
reqs: [FR-102, FR-501]
pattern: RateLimitedAdapter
---

# CL-ING-AOU-003 — `ArxivMetadataAdapter`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** arXiv Atom XML 단건·소량 조회 어댑터(3.1초 간격 및 단일 동시성 준수).
- **비책임 (Does NOT Own):** 타 계층·타 Bounded Context의 영속성·UI·외부 프로토콜 세부 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **소스 파일:** `backend/src/main/java/com/citelens/ingestion/adapter/out/external/ArxivMetadataAdapter.java`
- **패턴 / 계층:** `RateLimitedAdapter` (`ingestion` / `adapter-out`)
- **불변식:** 생성자/컴팩트 생성자 검증 및 `@citelens-*` 의존성 선언 일치 유지.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `RateLimitedAdapter` 패턴으로 파일 응집도를 높이고 변경 폭발 반경(Blast Radius)을 단일 책임 파일로 격리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 하단 `AUTO-INDEX` 블록에 실제 코드 `import`, 선언 의존성, 역참조 호출자(`used_by`), 크로스스택 링크, 연관 테스트가 자동 주입된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 수정 전 `query_index.py --impact CL-ING-AOU-003`로 직·간접 영향 범위를 확인하고, 의존성 변경 시 `@citelens-depends-on`과 `index_codebase.py --sync`를 함께 수행한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: `v1.0` 핵심 기능 구현 최초 작성 (`FR-102, FR-501`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-AOU-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/adapter/out/external/ArxivMetadataAdapter.java`](../../../../backend/src/main/java/com/citelens/ingestion/adapter/out/external/ArxivMetadataAdapter.java) (`78줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `adapter-out`
- **요구사항:** `FR-102`, `FR-103`, `FR-501`, `NFR-09`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-AOU-017`](CL-ING-AOU-017.md) — Redirect.NEVER·수동 2홉 검증·포트 화이트리스트·Content-Length/BodySubscriber 상한 HTTP 클라이언트 (`ingestion/adapter-out`, `declared`)
- [`CL-ING-AOU-018`](CL-ING-AOU-018.md) — XXE 방어·크기 상한·오류 엔트리 거부·ID 일치 검증이 적용된 arXiv Atom XML 파서 (`ingestion/adapter-out`, `declared`)
- [`CL-ING-POU-004`](CL-ING-POU-004.md) — 외부 학술 API 중앙 토큰 버킷 Rate Limiter 포트 (`ingestion/port-out`, `code_import`)
- [`CL-ING-POU-009`](CL-ING-POU-009.md) — OpenAlex 미색인 arXiv 논문 폴백 조회 반부패(ACL) 포트 (`ingestion/port-out`, `code_import`)
- [`CL-PPR-DOM-002`](../paper/CL-PPR-DOM-002.md) — arXiv ID 정규화 및 버전 접미사(vN) 분리 값 객체 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-011`](../paper/CL-PPR-DOM-011.md) — 외부 학술 소스에서 정규화된 논문 적재 초안 record (신뢰성 메타데이터 포함) (`paper/domain`, `code_import`)
- [`CL-SHR-CFG-003`](../shared/CL-SHR-CFG-003.md) — Gemini, 프롬프트 버전, Dry-Run, 학술 API, GROBID, 비동기 작업 설정 불변 record (`shared/config`, `code_import`)
- [`CL-SHR-DOM-004`](../shared/CL-SHR-DOM-004.md) — OWASP API7 SSRF 방어(화이트리스트·HTTPS·DNS 해석 후 사설/메타 IPv4·IPv6 차단) 및 안전 URL 정제기 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
