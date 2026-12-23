---
id: CL-LNS-AOU-003
feature: lens
layer: adapter-out
file: backend/src/main/java/com/citelens/lens/adapter/out/external/GrobidFullTextAdapter.java
reqs: [FR-402, NFR-05, NFR-07]
pattern: ExternalParserAdapter
---

# CL-LNS-AOU-003 — GrobidFullTextAdapter

## 1. 책임과 비책임 경계
- **책임:** OA PDF를 메모리(15MB 상한)로만 조회해 GROBID `/api/processFulltextDocument`에 전송하고, XXE 방어가 적용된 TEI XML 파서로 `IndexedDocument`를 생성한 뒤 바이트를 즉시 파기한다.
- **비책임:** PDF 파일 디스크/DB 영속 저장 금지(`NFR-07`).

## 2. 공개 계약 및 불변식
- `@Order(2)`. Resilience4j `CircuitBreaker` + `Bulkhead(2)`. 실패·타임아웃 시 `Optional.empty()` 반환.

## 3. 적용 OOP 패턴 및 선택 근거
- Strategy 구현체 + 장애 격리로 GROBID 장애 시 `ABSTRACT_ONLY` 자동 강등을 보장한다.

## 4. 연관 컴포넌트 상호작용
- `FullTextSourcePort` 구현체로 `RunFullTextLensHandler`가 호출한다.

## 5. 수정 시 에이전트 주의사항
- `DocumentBuilderFactory` XXE 비활성화 플래그를 절대 제거하지 않는다.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-402`, `NFR-05`, `NFR-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-AOU-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/adapter/out/external/GrobidFullTextAdapter.java`](../../../../backend/src/main/java/com/citelens/lens/adapter/out/external/GrobidFullTextAdapter.java) (`173줄`, `java`)
- **Bounded Context / Layer:** `lens` / `adapter-out`
- **요구사항:** `FR-402`, `NFR-05`, `NFR-07`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-DOM-006`](CL-LNS-DOM-006.md) — 문장 ID(sec{N}_s{M}) 앵커링된 원문 문서 및 초록 분할 불변 모델 (`lens/domain`, `code_import`)
- [`CL-LNS-DOM-009`](CL-LNS-DOM-009.md) — 본문 근거 검증 분석 대상 논문 메타 스냅샷(OA 라이선스·PMCID·분야 포함) (`lens/domain`, `code_import`)
- [`CL-LNS-POU-004`](CL-LNS-POU-004.md) — OA 본문 파서 전략 포트(Europe PMC JATS XML, GROBID TEI XML) (`lens/port-out`, `code_import`)
- [`CL-SHR-CFG-003`](../shared/CL-SHR-CFG-003.md) — Gemini, 프롬프트 버전, Dry-Run, 학술 API, GROBID, 비동기 작업 설정 불변 record (`shared/config`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
