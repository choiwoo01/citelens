# ADR-002: 학술 API 반부패 계층(ACL), Batch Coalescing 및 JDBC Batch/COPY 멱등 대량 적재

- **상태:** Accepted
- **작성일:** 2026-12-23
- **적용 버전:** v1.0 ~ v1.1
- **관련 요구사항:** `FR-102`, `FR-501`, `NFR-03`, `NFR-07`

---

## 1. 배경 및 문제 상황 (Context)
- OpenAlex(일 \$1.00 미만 크레딧 예산), Semantic Scholar(1 RPS), arXiv(3초당 1요청·단일 연결) API는 서로 다른 ID 체계(`DOI`, `arXiv` 버전, `OpenAlex ID`, `S2 ID`), 스키마, Rate Limit을 갖는다.
- 논문별 단건 GET 호출(N+1)과 단건 DB `INSERT` 반복을 사용하면 2,000~50,000편 Snowball 시드 적재 시 `429 Too Many Requests` 에러·예산 고갈·장시간 적재 병목과 프리프린트-정식 출판본 중복 레코드가 발생한다.

## 2. 검토한 대안 (Considered Options)
1. **대안 A (채택): `PaperMetadataPort` ACL + Batch Coalescing + JDBC Batch/`COPY` & 멱등 `ON CONFLICT` Upsert**
   - 외부 응답 차이와 ID 정규화(`10.48550/arxiv.*` 강등, arXiv 버전 분리)를 어댑터·값 객체 경계에 격리하고, S2 `POST /paper/batch`(최대 500건)·OpenAlex 파이프 필터(최대 50건)와 DB 일괄 Upsert로 처리량을 극대화한다.
2. **대안 B (기각): 도메인 서비스가 외부 API SDK/DTO를 직접 호출하고 JPA `save()` 단건 루프 실행**
   - 외부 스키마 변경이 도메인 전체로 전파되며, 1 RPS 제한과 JPA 1차 캐시 누적/단건 왕복 때문에 `429` 에러와 느린 적재 속도가 필연적으로 발생한다.
3. **대안 C (기각): 실시간 사용자 요청마다 외부 학술 API를 직접 프록시 조회**
   - Dry-Run `p95 200ms` SLO 달성이 불가능하며, 외부 장애가 핵심 검색 가용성을 즉시 무너뜨린다.

## 3. 결정 사항 및 근거 (Decision)
- 도메인은 순수 `PaperMetadataPort`와 정규화 값 객체(`Doi`, `ArxivId`, `CanonicalPaperId`)에만 의존한다.
- 외부 조회는 Batch Coalescing을 강제하고, 영속 적재는 **`BulkPaperUpsertPort` 뒤에서 JDBC Batch 또는 PostgreSQL `COPY` + 멱등 `ON CONFLICT` Upsert**로 수행한다.
- `EXP-06`에서 단건 `INSERT` 대비 `rows/s`, 전체 배치 소요 시간, 재실행 시 중복 레코드 **0건**을 실측 검증한다.

## 4. 결과 및 트레이드오프 (Consequences & Trade-offs)
- **기대 효과 (Pros):**
  - 외부 API 호출 수 수십~수백 배 절감(`429` 0건 기반 확보) 및 DB 적재 처리량 대폭 향상
  - 프리프린트와 정식 학회 출판본이 서로 다른 시점에 유입되어도 단일 `paper_id`로 병합됨
  - Open Access 라이선스 화이트리스트 필터를 어댑터 입구에서 일괄 적용(`NFR-07`)
- **감수하는 한계/비용 (Cons & Risks):**
  - 배치 중 일부 ID 실패 시 부분 실패 격리 및 재시도 설계(Chunk 분할·에러 코드 기록)가 필요함
  - `COPY` 사용 시 영속성 컨텍스트(JPA 1차 캐시)와 우회되므로 배치 완료 후 통계/캐시 정합성 고려가 필요함

## 5. 향후 전환 트리거 (Evolution Threshold)
- 신규 학술 소스(예: Crossref, DBLP) 추가 시 **도메인 코드 수정 없이 어댑터만 추가**해 ACL 경계를 검증한다.
- 일일 신규 적재량이 **50만 행을 초과**하거나 배치 소요 시간이 **30분을 초과**하면 날짜/소스별 스테이징 파티션 테이블 및 별도 수집 워커 프로세스로 분리한다.
