---
id: CL-PPR-DOM-017
feature: paper
layer: domain
file: backend/src/main/java/com/citelens/paper/domain/PeerReviewStatusClassifier.java
reqs: [FR-102, FR-302, NFR-04]
pattern: DomainPolicy
---

# CL-PPR-DOM-017 — `PeerReviewStatusClassifier`

## 1. 책임과 비책임 경계
- **책임:** `VenueTier`와 `TrustSignals`를 입력받아 `ReviewStatus`와 `DocumentType`을 결정론적으로 산정한다.
- **비책임:** 외부 CSV/API 조회 및 DB 저장.

## 2. 공개 계약 및 불변식
- 우선순위: ① 노이즈(`paratext`/`erratum`/`editorial`/`letter`) 제외 → ② Retraction Watch 세부 사유(`Retraction` → `RETRACTED`, `Expression of concern` → `CONCERN_FLAGGED`, OpenAlex 이진 플래그 보정) → ③ `locations[]` 전수 + 권위 신호(`DBLP`, `DOAJ`, `CWTS Core`, `TOP_CONF`/`TOP_JOURNAL`) 기반 승격.

## 3. 적용 OOP 패턴 및 선택 근거
- 순수 Java 21 Domain Policy로 구현해 외부 인프라 없이 경계 케이스 단위 테스트(`PaperDomainUnitTest`)로 100% 검증한다.

## 4. 연관 컴포넌트 상호작용
- `CL-PPR-CFG-001`이 빈 등록하고 `CL-ING-AOU-004`, `CL-ING-AOU-006`, `CL-ING-AOU-007`이 재사용한다.

## 5. 수정 시 에이전트 주의사항
- `Expression of concern`을 `RETRACTED`로 오판하지 않도록 Retraction Watch 체크가 OpenAlex `openAlexRetracted` 보다 먼저 실행되어야 한다(`ADR-008`).

## 6. 변경 이력
- `2026-12-23`: Stage A 최초 작성 (`ADR-008`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-DOM-017`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/domain/PeerReviewStatusClassifier.java`](../../../../backend/src/main/java/com/citelens/paper/domain/PeerReviewStatusClassifier.java) (`105줄`, `java`)
- **Bounded Context / Layer:** `paper` / `domain`
- **요구사항:** `FR-102`, `FR-302`, `NFR-04`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-004`](CL-PPR-DOM-004.md) — 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형 (`paper/domain`, `declared`)
- [`CL-PPR-DOM-013`](CL-PPR-DOM-013.md) — 학술 문서 유형(연구 논문, 메인 학회, 서베이, 워크숍, 프리프린트, 노이즈) 열거형 (`paper/domain`, `declared`)
- [`CL-PPR-DOM-014`](CL-PPR-DOM-014.md) — 동료심사 및 사후 철회 신뢰성 등급 상태 열거형 (`paper/domain`, `declared`)
- [`CL-PPR-DOM-015`](CL-PPR-DOM-015.md) — 다중 학술 소스 신뢰성 판별 원시 신호 불변 record (`paper/domain`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-004`](../ingestion/CL-ING-AOU-004.md) — OpenAlex Work JSON 전체 locations 순회·FWCI·Topics·동료심사 신호 매퍼 (`ingestion/adapter-out`)
- [`CL-ING-AOU-006`](../ingestion/CL-ING-AOU-006.md) — Retraction Watch CSV 로컬 사전 기반 철회·우려 표명 구분 보강 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-007`](../ingestion/CL-ING-AOU-007.md) — DOAJ OA 동료심사 저널 로컬 화이트리스트 보강 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-009`](../ingestion/CL-ING-AOU-009.md) — DBLP CS/AI Spoke 보강 어댑터(DOI 조회·DBLP 별칭·워크숍 분리·CircuitBreaker/Bulkhead) (`ingestion/adapter-out`)
- [`CL-ING-AOU-010`](../ingestion/CL-ING-AOU-010.md) — Europe PMC BIOMED_HEALTH Spoke 플러그인(PMID/PMCID·MeSH·출판유형·OA JATS 보강) (`ingestion/adapter-out`)
- [`CL-PPR-CFG-001`](CL-PPR-CFG-001.md) — venue-dictionary.json 로드 및 paper 도메인 정책 빈 조립 (`paper/config`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/paper/domain/PaperDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/paper/domain/PaperDomainUnitTest.java)
<!-- AUTO-INDEX:END -->
