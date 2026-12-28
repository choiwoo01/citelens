---
id: CL-ING-CFG-001
feature: ingestion
layer: config
file: backend/src/main/java/com/citelens/ingestion/config/IngestionConfig.java
reqs: [FR-501, NFR-03]
pattern: BeanConfig
---

# CL-ING-CFG-001 — `IngestionConfig`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 학술 API RestClient 타임아웃 설정 및 일일 예산 추적기 빈 등록.
- **비책임 (Does NOT Own):** 타 계층·타 Bounded Context의 영속성·UI·외부 프로토콜 세부 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **소스 파일:** `backend/src/main/java/com/citelens/ingestion/config/IngestionConfig.java`
- **패턴 / 계층:** `BeanConfig` (`ingestion` / `config`)
- **불변식:** 생성자/컴팩트 생성자 검증 및 `@citelens-*` 의존성 선언 일치 유지.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `BeanConfig` 패턴으로 파일 응집도를 높이고 변경 폭발 반경(Blast Radius)을 단일 책임 파일로 격리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 하단 `AUTO-INDEX` 블록에 실제 코드 `import`, 선언 의존성, 역참조 호출자(`used_by`), 크로스스택 링크, 연관 테스트가 자동 주입된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 수정 전 `query_index.py --impact CL-ING-CFG-001`로 직·간접 영향 범위를 확인하고, 의존성 변경 시 `@citelens-depends-on`과 `index_codebase.py --sync`를 함께 수행한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: `v1.0` 핵심 기능 구현 최초 작성 (`FR-501, NFR-03`)
- `2026-12-28`: Stage 3 (`v2.2`) `CitationStanceClassifier` 도메인 빈 등록 추가 (`FR-303`)
- `2026-12-28`: CP1 감사 수정 (`F-05`) — 공유 `semanticScholarCircuitBreaker`·`semanticScholarBulkhead` 빈 등록

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-CFG-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/config/IngestionConfig.java`](../../../../backend/src/main/java/com/citelens/ingestion/config/IngestionConfig.java) (`105줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `config`
- **요구사항:** `FR-102`, `FR-303`, `FR-501`, `NFR-03`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-DOM-002`](CL-ING-DOM-002.md) — OpenAlex 일일 크레딧 예산(마이크로달러) 원자적 추적 및 하드캡 차단기 (`ingestion/domain`, `code_import`)
- [`CL-ING-DOM-003`](CL-ING-DOM-003.md) — seed-60-papers.json 기반 분야별 arXiv ID 시드 카탈로그 및 선택 해석기 (`ingestion/domain`, `code_import`)
- [`CL-ING-DOM-004`](CL-ING-DOM-004.md) — Semantic Scholar intents 및 단어 경계·부정 회피 정규식 기반 지지·반박·언급 결정론적 분류기 (`ingestion/domain`, `code_import`)
- [`CL-SHR-CFG-003`](../shared/CL-SHR-CFG-003.md) — Gemini, 프롬프트 버전, Dry-Run, 학술 API, GROBID, 비동기 작업 설정 불변 record (`shared/config`, `code_import`)
- [`CL-SHR-DOM-004`](../shared/CL-SHR-DOM-004.md) — OWASP API7 SSRF 방어(화이트리스트·HTTPS·DNS 해석 후 사설/메타 IPv4·IPv6 차단) 및 안전 URL 정제기 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
