---
id: CL-LNS-DOM-004
feature: lens
layer: domain
file: backend/src/main/java/com/citelens/lens/domain/PaperLens.java
reqs: [FR-401, FR-402, NFR-04]
pattern: DomainAggregate
---

# CL-LNS-DOM-004 — `PaperLens`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 5축 저자 관점 분석 결과 불변 도메인 모델.
- **비책임 (Does NOT Own):** 타 계층·타 Bounded Context의 영속성·UI·외부 프로토콜 세부 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **소스 파일:** `backend/src/main/java/com/citelens/lens/domain/PaperLens.java`
- **패턴 / 계층:** `DomainAggregate` (`lens` / `domain`)
- **불변식:** 생성자/컴팩트 생성자 검증 및 `@citelens-*` 의존성 선언 일치 유지.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `DomainAggregate` 패턴으로 파일 응집도를 높이고 변경 폭발 반경(Blast Radius)을 단일 책임 파일로 격리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 하단 `AUTO-INDEX` 블록에 실제 코드 `import`, 선언 의존성, 역참조 호출자(`used_by`), 크로스스택 링크, 연관 테스트가 자동 주입된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 수정 전 `query_index.py --impact CL-LNS-DOM-004`로 직·간접 영향 범위를 확인하고, 의존성 변경 시 `@citelens-depends-on`과 `index_codebase.py --sync`를 함께 수행한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: `v1.0` 핵심 기능 구현 최초 작성 (`FR-401, FR-402, NFR-04`)
- `2026-12-28`: Stage 3 (`v2.2`) `Evidence`에 `contextBefore`/`contextAfter`/`oaSourceUrl`, `NFR-07` 길이 상한(600/300/300/총1200) 및 `http(s)` 검증 추가 (`NFR-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-DOM-004`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/domain/PaperLens.java`](../../../../backend/src/main/java/com/citelens/lens/domain/PaperLens.java) (`127줄`, `java`)
- **Bounded Context / Layer:** `lens` / `domain`
- **요구사항:** `FR-401`, `FR-402`, `NFR-04`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-DOM-001`](CL-LNS-DOM-001.md) — 단일 논문 저자 관점 5축 코드 열거형 (`lens/domain`, `declared`)
- [`CL-LNS-DOM-003`](CL-LNS-DOM-003.md) — 프롬프트 버전 식별자 불변 값 객체 (`lens/domain`, `declared`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-004`](../shared/CL-SHR-DOM-004.md) — OWASP API7 SSRF 방어(화이트리스트·HTTPS·DNS 해석 후 사설/메타 IPv4·IPv6 차단) 및 안전 URL 정제기 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-AIN-001`](CL-LNS-AIN-001.md) — PaperLensResponse OpenAPI 1:1 매핑 응답 DTO (`lens/adapter-in`)
- [`CL-LNS-AIN-003`](CL-LNS-AIN-003.md) — 저자 관점 5축 조회·본문 비동기 Outbox 등록(202)·초록 동기 분석(200) 컨트롤러 (`lens/adapter-in`)
- [`CL-LNS-AIN-004`](CL-LNS-AIN-004.md) — Diff Lens 비교 매트릭스·종합 응답 OpenAPI 1:1 매핑 DTO 및 명시적 Mapper (`lens/adapter-in`)
- [`CL-LNS-AOU-001`](CL-LNS-AOU-001.md) — paper_lenses JSONB(검증·누락 축 복원), 본문 후보 조회 및 완료 작업 영속 어댑터 (`lens/adapter-out`)
- [`CL-LNS-AOU-002`](CL-LNS-AOU-002.md) — Gemini generateContent(x-goog-api-key, responseJsonSchema, 단일 축 재시도) 어댑터 (`lens/adapter-out`)
- [`CL-LNS-AOU-005`](CL-LNS-AOU-005.md) — Diff Lens 단일 배치 조회 및 lens_comparisons JSONB 캐시 영속 어댑터 (`lens/adapter-out`)
- [`CL-LNS-AOU-006`](CL-LNS-AOU-006.md) — Gemini 기반 Diff Lens 종합 어댑터(월간 예산 가드·응답 1MB 상한·CircuitBreaker) (`lens/adapter-out`)
- [`CL-LNS-AOU-007`](CL-LNS-AOU-007.md) — 저자 목록(EXISTS 최적화)·동료심사 대표 분석 논문(id DESC)·author_trajectories 영속 어댑터 (`lens/adapter-out`)
- [`CL-LNS-AOU-008`](CL-LNS-AOU-008.md) — Gemini 저자 관점 진화 궤적 어댑터(월간 예산 가드·10K자 상한·응답 1MB 상한·CircuitBreaker) (`lens/adapter-out`)
- [`CL-LNS-APP-001`](CL-LNS-APP-001.md) — 저장된 저자 관점 조회 유스케이스 핸들러 (`lens/application`)
- [`CL-LNS-APP-002`](CL-LNS-APP-002.md) — 멱등 확인·외부 LLM 호출·원문 검증(트랜잭션 분리) 기반 초록 관점 추출 핸들러 (`lens/application`)
- [`CL-LNS-APP-003`](CL-LNS-APP-003.md) — OA 정책 판정·본문 파싱(JATS/GROBID)·원문 검증(>=0.90)·단일 축 1회 재시도 핸들러 (`lens/application`)
- [`CL-LNS-APP-004`](CL-LNS-APP-004.md) — 0-LLM 5축 비교 매트릭스·422 사전 검증·Single-Flight 종합 캐시·Outbox 큐잉 핸들러 (`lens/application`)
- [`CL-LNS-APP-006`](CL-LNS-APP-006.md) — 저장된 저자 관점 진화 궤적 조회 및 최신 지문 대비 stale 판정 핸들러 (`lens/application`)
- [`CL-LNS-APP-007`](CL-LNS-APP-007.md) — 저자 대표 분석 논문(2~6편) 기반 관점 진화 궤적 Single-Flight 생성·지문 캐시·검증 핸들러 (`lens/application`)
- [`CL-LNS-DOM-008`](CL-LNS-DOM-008.md) — NFKC·합자·하이픈·인용괄호 정규화 기반 문장 ID 원문 근거 검증기(>=0.90 치환) (`lens/domain`)
- [`CL-LNS-DOM-010`](CL-LNS-DOM-010.md) — 다중 논문 5축 비교 매트릭스(Diff Lens) 불변 모델, 버전 포함 SHA-256 해시 및 ID/바이트 정제기 (`lens/domain`)
- [`CL-LNS-DOM-012`](CL-LNS-DOM-012.md) — 저자 관점 진화 궤적의 논문 쌍·연대순·축·문장 ID((paperId, sentenceId)) 및 UTF-8 바이트 상한 검증기 (`lens/domain`)
- [`CL-LNS-PIN-001`](CL-LNS-PIN-001.md) — 저장된 저자 관점 5축 결과 조회 유스케이스 포트 (`lens/port-in`)
- [`CL-LNS-PIN-003`](CL-LNS-PIN-003.md) — 본문 파싱·원문 근거 검증(>=0.90)·1회 축 재시도 기반 저자 관점 실행 포트 (`lens/port-in`)
- [`CL-LNS-POU-001`](CL-LNS-POU-001.md) — 저자 관점 및 완료 작업 레코드 영속화 포트 (`lens/port-out`)
- [`CL-LNS-POU-003`](CL-LNS-POU-003.md) — 외부 LLM(Gemini) 5축 저자 관점 추출 및 단일 축 재시도 포트 (`lens/port-out`)
- [`CL-LNS-POU-005`](CL-LNS-POU-005.md) — Diff Lens 배치 메타/관점 조회 및 SHA-256 종합 캐시 영속 포트 (`lens/port-out`)
- [`CL-LNS-POU-006`](CL-LNS-POU-006.md) — 외부 LLM(Gemini) Diff Lens 합의·상충·연구 공백 종합 포트 (`lens/port-out`)
- [`CL-LNS-POU-007`](CL-LNS-POU-007.md) — 저자 프로필·대표 분석 논문(2~6편)·궤적 영속 아웃바운드 포트 (`lens/port-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/lens/domain/EvidenceVerifierUnitTest.java`](../../../../backend/src/test/java/com/citelens/lens/domain/EvidenceVerifierUnitTest.java)
- [`backend/src/test/java/com/citelens/lens/domain/PaperLensUnitTest.java`](../../../../backend/src/test/java/com/citelens/lens/domain/PaperLensUnitTest.java)
<!-- AUTO-INDEX:END -->
