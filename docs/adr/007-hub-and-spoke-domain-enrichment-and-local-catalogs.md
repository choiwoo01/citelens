# ADR-007: Hub-and-Spoke 분야별 보강 및 로컬 권위 사전 채택

- **상태:** Accepted
- **작성일:** 2026-12-23
- **적용 버전:** v1.1 (Stage A) ~ v1.2
- **관련 요구사항:** `FR-101`, `FR-102`, `FR-501`, `NFR-01`, `NFR-03`

---

## 1. 배경 및 문제 상황 (Context)
- CiteLens를 CS/AI 외 의학·바이오 등 다분야로 확장할 때, 분야마다 권위 있는 서지 DB와 분류 체계가 다르다(예: CS/AI는 DBLP·ICORE, 의학은 Europe PMC·MeSH, 전 분야 철회·OA는 Crossref/Retraction Watch·DOAJ).
- 검색 시점에 사용자가 고른 분야의 외부 API를 실시간으로 분산 호출하면 ① **인용 그래프 단절**(DBLP는 인용 간선이 없음), ② **Entity Resolution 중복 폭발**(DOI/arXiv/PMID/DBLP Key 불일치), ③ **지연·Rate Limit 429·장애 전파**가 동시에 발생한다.

## 2. 검토한 대안 (Considered Options)
1. **대안 A (채택): Hub-and-Spoke 수집 보강 + 로컬 권위 사전** — OpenAlex를 전 분야 통합 코어(Hub)로 로컬 PostgreSQL에 적재하고, 수집·보강 단계에서 `PaperEnrichmentPort` 전략 인터페이스(Spoke)와 무료 로컬 CSV/JSON 사전(Retraction Watch, DOAJ, ICORE)으로 교차 검증한다.
2. **대안 B (기각): 검색 시점 분야별 외부 API 실시간 분산 조회** — 응답 지연이 외부 API 최장 꼬리 지연에 묶이고 인용 트리 교차 탐색(`CS ↔ 의학`)이 끊긴다.
3. **대안 C (보류): 처음부터 전 분야 벌크 덤프(OpenAlex S3 + `dblp.xml.gz`) 일괄 적재** — 로컬 WSL2 디스크/RAM 부담이 커 1인 MVP 속도를 해친다.

## 3. 결정 사항 및 근거 (Decision)
- 모든 검색·Dry-Run·의존성 트리는 **로컬 PostgreSQL 통합 그래프**에서만 실행해 외부 API 호출 0건과 `NFR-01`(p95 200ms) / `NFR-02`(p95 500ms)를 보호한다.
- 수집·보강 단계는 `PaperEnrichmentPort` Strategy 인터페이스로 추상화해 `RetractionWatchCatalogAdapter`(철회 vs 우려 표명), `DoajCatalogAdapter`(ISSN-L OA 저널 검증), `DblpEnrichmentAdapter`(`v1.1` CS/AI Spoke), `EuropePmcEnrichmentAdapter`(`v1.2` 의학/바이오 Spoke 플러그인)를 코어 코드 수정 없이 추가한다.
- 무료 공개 CSV 사전(`Retraction Watch`, `DOAJ`, `ICORE`)은 로컬 리소스로 배치 적재해 외부 API 호출 비용과 429 위험을 0으로 줄인다.

## 4. 결과 및 트레이드오프 (Consequences & Trade-offs)
- **기대 효과 (Pros):**
  - 교차 도메인 인용 그래프 무결성 유지 및 `DBLP`/`PMID`/`PMCID`/`DOI`/`ARXIV` 별칭 통합 병합.
  - 신규 학문 분야 추가 시 도메인/쿼리 엔진 수정 최소화(OCP 준수).
- **감수하는 한계/비용 (Cons & Risks):**
  - 로컬 사전 갱신 주기(일/월 배치)만큼 최신 철회·신규 저널 반영 지연이 발생한다.
  - 초기 샘플 사전은 대표 항목만 포함하므로 운영 전 일 배치 동기화 파이프라인 연결이 필요하다.

## 5. 향후 전환 트리거 (Evolution Threshold)
- 일 신규 보강 대상 논문이 **5만 건 이상**이거나 DBLP/Crossref 보강 배치 소요 시간이 **30분을 초과**할 경우, `dblp.xml.gz` 및 OpenAlex CC0 S3 스냅샷 기반 오프라인 스테이징 워커로 전환한다.
