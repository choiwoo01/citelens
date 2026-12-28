---
id: CL-ING-AOU-004
feature: ingestion
layer: adapter-out
file: backend/src/main/java/com/citelens/ingestion/adapter/out/external/OpenAlexWorkMapper.java
reqs: [FR-102, NFR-04, NFR-07]
pattern: ExplicitMapper
---

# CL-ING-AOU-004 — `OpenAlexWorkMapper`

## 1. 책임과 비책임 경계
- **책임:** OpenAlex Work JSON의 **모든 `locations[]`**를 전수 순회해 정식 출판본 승격 신호·`fwci`·`cited_by_percentile_year`·4계층 `topics`·`type`·`is_retracted`/`is_pulled`를 파싱하고 노이즈 문서를 제외한다.
- **비책임:** HTTP 통신 및 일일 예산 추적(`CL-ING-AOU-002` 담당).

## 2. 공개 계약 및 불변식
- `mapWork(JsonNode work)` -> `NormalizedPaperDraft` (노이즈/제목누락/ID누락 시 `null`).

## 3. 적용 OOP 패턴 및 선택 근거
- HTTP 어댑터에서 JSON 매핑 책임을 분리해 단일 파일 250줄 상한을 지키고 단위/통합 검증 효율을 높인다.

## 4. 연관 컴포넌트 상호작용
- `CL-ING-AOU-002`가 호출하고, `CL-PPR-DOM-005`/`006`/`017` 도메인 정책을 조합한다.

## 5. 수정 시 에이전트 주의사항
- `primary_location`만 읽으면 arXiv가 대표 위치인 AI 정식 학회 논문이 프리프린트로 오판되므로 `locations[]` 전수 검사를 유지한다.

## 6. 변경 이력
- `2026-12-23`: Stage A 최초 작성 (`ADR-008`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-AOU-004`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/adapter/out/external/OpenAlexWorkMapper.java`](../../../../backend/src/main/java/com/citelens/ingestion/adapter/out/external/OpenAlexWorkMapper.java) (`230줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `adapter-out`
- **요구사항:** `FR-102`, `FR-103`, `NFR-04`, `NFR-07`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-AOU-015`](CL-ING-AOU-015.md) — OpenAlex authorships JSON에서 정규화 저자 목록(최대 20명) 추출기 (`ingestion/adapter-out`, `declared`)
- [`CL-ING-AOU-020`](CL-ING-AOU-020.md) — OpenAlex abstract_inverted_index 역색인 초록 복원 헬퍼 (`ingestion/adapter-out`, `declared`)
- [`CL-PPR-DOM-001`](../paper/CL-PPR-DOM-001.md) — DOI 정규화 및 10.48550/arxiv.* 프리프린트 강등 식별 값 객체 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-002`](../paper/CL-PPR-DOM-002.md) — arXiv ID 정규화 및 버전 접미사(vN) 분리 값 객체 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-003`](../paper/CL-PPR-DOM-003.md) — 외부 학술 식별자 유형(DOI, ARXIV, OPENALEX, S2, DBLP, PMID, PMCID) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-004`](../paper/CL-PPR-DOM-004.md) — 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-005`](../paper/CL-PPR-DOM-005.md) — 학회·저널 별칭 사전 기반 VenueTier, ICORE 랭크, 워크숍 판별 정책 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-006`](../paper/CL-PPR-DOM-006.md) — 라플라스 스무딩 기반 최근 피인용 가속도 계산기 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-011`](../paper/CL-PPR-DOM-011.md) — 외부 학술 소스에서 정규화된 논문 적재 초안 record (신뢰성 메타데이터 포함) (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-012`](../paper/CL-PPR-DOM-012.md) — 연구 분야 프로파일(CS_AI, BIOMED_HEALTH, GENERAL) 열거형 및 OpenAlex 매핑 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-014`](../paper/CL-PPR-DOM-014.md) — 동료심사 및 사후 철회 신뢰성 등급 상태 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-015`](../paper/CL-PPR-DOM-015.md) — 다중 학술 소스 신뢰성 판별 원시 신호 불변 record (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-016`](../paper/CL-PPR-DOM-016.md) — 분야 프로파일·Topics·문서유형·동료심사 상태·FWCI 통합 메타데이터 record (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-017`](../paper/CL-PPR-DOM-017.md) — 다중 신호(locations 전수·RetractionWatch·DOAJ·CWTS·DBLP) 기반 동료심사 및 문서유형 판정기 (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-002`](CL-ING-AOU-002.md) — OpenAlex 파이프 배치 조회 및 SSRF/크기 상한/중앙 Rate Limit·예산 가드 어댑터 (`ingestion/adapter-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java)
<!-- AUTO-INDEX:END -->
