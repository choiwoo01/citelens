# 개발 일지 07 — Stage C (`v1.2`): `FR-402` GROBID/JATS 근거 검증 · `FR-502` Outbox/Lease/DLQ · `BIOMED_HEALTH` 플러그인

- **일자:** `2026-12-23`
- **세션 ID:** `0c4152a0-1db8-41a4-a24e-ed48c2bcfddf`
- **커밋 체크포인트:** Checkpoint 1(`cbed741`, 백엔드 Slices 1~3) + Checkpoint 2(프론트엔드 `v1.2` + `EXP-05` + 감사)
- **벤치마크 원문:** [2026-12-23-04-exp05-v1-2-async-evidence-fault.md](../benchmarks/2026-12-23-04-exp05-v1-2-async-evidence-fault.md)

---

## 1. 요구사항 및 설계 의도
- 추가 Flyway DDL 없이 기존 `V3`/`V4` 스키마를 활용해 **7번째 Bounded Context `analysisjob`**을 완성하고 **7/7 전체 슬라이스 활성화** 달성.
- **`FR-402`:** `OaLicensePolicy`(명시적 OA 화이트리스트), `IndexedDocument`(`sec{N}_s{M}`), `EvidenceVerifier`(NFKC·합자·줄바꿈 하이픈·인용 괄호 정규화 $\ge 0.90$ → 서버 원본 치환), `EuropePmcFullTextAdapter`(JATS 우선, XXE 방어), `GrobidFullTextAdapter`(TEI, 15MB 인메모리, XXE 방어, 실패 시 `ABSTRACT_ONLY` 강등), 단일 축 최대 1회 재시도 후 `OMITTED_UNVERIFIED` 격리.
- **`FR-502`:** `POST /api/v1/papers/{paperId}/lens/jobs` 이중 모드(`FULL_TEXT`→Outbox `202 Accepted`, `ABSTRACT_FALLBACK`→동기 `200 OK`), Redis Short-Lock(5s) + DB Unique + `FOR UPDATE SKIP LOCKED` + DB Lease(90s) + Fencing 조건 + 지수 백오프(`10s→30s→90s`) + `DLQ` + `GET /api/v1/jobs/{jobId}`.
- **`ADR-007` OCP:** `EuropePmcEnrichmentAdapter` (`BIOMED_HEALTH`) 플러그인을 코어 수정 `0줄`로 추가.

---

## 2. 가설 → 지표 → 실패/수정 인과 로그

| 단계 | 가설 | 관측 지표 / 실패 | 수정 조치 및 결과 |
| --- | --- | --- | --- |
| 컴파일 | `TrustSignals` 필드명 일치 | `EuropePmcEnrichmentAdapter.java:148` `isInDblp()` symbol 없음 | 실제 레코드 메서드 **`dblpVerified()`**로 수정(`cbed741`) |
| 실DB 통합(`F-13`) | `paper_external_ids` 컬럼이 `id_value`일 것 | Testcontainers PostgreSQL 16 실행 시 4건 실패(`lastErrorCode=PROCESSING_ERROR`) | `V1` 스키마 실제 컬럼명 **`external_id`**로 `JdbcPaperLensAdapter`·테스트 시드 수정 |
| `EvidenceVerifier` 실효성 | JATS 본문 테스트 통과 | 스텁이 `sec0_s01`을 반환하자 `EvidenceVerifier`가 5개 축 전건을 `OMITTED_UNVERIFIED`로 정확히 격리 | 스텁 ID를 본문 ID `sec1_s01`로 수정 → **`FULL_TEXT_VERIFIED`** + `Discussion` 통과 |
| `lensApi.ts` 링크 | 크로스스택 자동 링크 | `${paperId}` 템플릿 문자열 표기가 OpenAPI `{paperId}`와 불일치 | `@citelens-endpoints`를 `{paperId}` 규격으로 정리해 `CL-JOB-AIN-002 ↔ CL-LNS-API-001` 자동 링크 성사 |

---

## 3. 7대 Zero-Trust Stage-Gate Audit 결과 (`Stage C / v1.2`)
1. **클린 빌드·패키징:** `clean bootJar test --no-daemon` 단일 `app.jar` (`68,247,513 B`, `-plain.jar` 없음), deprecation 경고 `0건`.
2. **실런타임·실DB·실캐시·장애 주입:** `Testcontainers` PostgreSQL `16.16` + Redis `7` + `WireMock 3.9.2` (`Swap: 0B`), `EXP-05` `265.49 → 12.62 ms`, 동시 20스레드 중복 `0건`, 429→`DLQ`, 만료 Lease 회수, GROBID `504`→`ABSTRACT_ONLY`, JATS→`FULL_TEXT_VERIFIED`.
3. **이중 아키텍처 게이트:** Python `validate_code_rules.py --strict` · `--check` (**`156/156`**, 7/7 Bounded Contexts, 위반 `0건`) + Java `ArchitectureFitnessTest` (**`10/10`**).
4. **API 계약 1:1 일치:** `openapi.yaml`(`0.6.0-v1.2`)과 `PaperLensController` / `AnalysisJobController` / `lensTypes.ts` 일치.
5. **보안·XXE·시크릿 위생:** 프로덕션 H2/시크릿/TS `any` **`0건`**, GROBID/JATS XML 파서 모두 `disallow-doctype-decl=true` XXE 방어 확인.
6. **테스트 현황:** Backend **`65/65` 통과** (`0 fail, 0 err, 0 skip`), Frontend `typecheck` · `lint` · `vitest` **`6 files / 11 tests (1.28s)`** · `vite build` (`402.61 kB / gzip 132.04 kB`).
7. **Git 위생:** `.env`, `backend/bin/`, `docs/chat-raw/` 제외 확인, `.githooks/pre-commit` 통과 후 커밋·푸시.
